package ru.nsu.hoi.spider;

import java.io.*;
import java.net.*;
import java.net.http.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

/** Обходит HTTP-ресурсы, начиная с корня сервера. */
public final class HttpSpider {
    private HttpSpider() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            System.err.println("Использование: HttpSpider <server-url>");
            System.err.println("Пример: HttpSpider http://localhost:8080");
            return;
        }

        URI serverUri = URI.create(args[0]);
        if (!"http".equalsIgnoreCase(serverUri.getScheme())) {
            throw new IllegalArgumentException("Поддерживается только http URL");
        }

        List<String> messages = new Spider(serverUri).crawl();
        Collections.sort(messages);
        for (String message : messages) {
            System.out.println(message);
        }
    }

    private static final class Spider {
        private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

        private final URI serverUri;
        private final HttpClient client = HttpClient.newHttpClient();
        private final Set<URI> visitedUris = ConcurrentHashMap.newKeySet();
        private final Queue<String> messages = new ConcurrentLinkedQueue<>();
        private final Phaser pendingRequests = new Phaser(1);

        Spider(URI serverUri) {
            this.serverUri = serverUri;
        }

        List<String> crawl() {
            try (ExecutorService workers = Executors.newVirtualThreadPerTaskExecutor()) {
                addRequest(workers, "/");
                // Главная нить ждёт, пока последний HTTP-запрос снимется с Phaser.
                pendingRequests.arriveAndAwaitAdvance();
            }
            return new ArrayList<>(messages);
        }

        private void addRequest(ExecutorService workers, String path) {
            URI requestUri;
            try {
                // Путь задаётся относительно корня исходного сервера, даже если начинается с //.
                String absolutePath = path.startsWith("/") ? path : "/" + path;
                String uri = serverUri.getScheme() + "://" + serverUri.getRawAuthority() + absolutePath;
                int fragment = uri.indexOf('#');
                requestUri = URI.create(fragment >= 0 ? uri.substring(0, fragment) : uri);
            } catch (IllegalArgumentException e) {
                System.err.printf("Некорректный путь %s: %s%n", path, e.getMessage());
                return;
            }
            if (!visitedUris.add(requestUri)) {
                return; // Один и тот же URI может встретиться у нескольких ресурсов.
            }

            pendingRequests.register();
            workers.submit(() -> {
                try {
                    ServerReply reply = load(requestUri);
                    messages.add(reply.message());
                    for (String successor : reply.successors()) {
                        addRequest(workers, successor);
                    }
                } catch (Exception e) {
                    // Ошибки пишем в stderr, чтобы stdout содержал только итоговые сообщения.
                    System.err.printf("Не удалось получить %s: %s%n", path, e.getMessage());
                } finally {
                    pendingRequests.arriveAndDeregister();
                }
            });
        }

        private ServerReply load(URI requestUri) throws IOException, InterruptedException {
            HttpRequest request = HttpRequest.newBuilder(requestUri)
                    .GET()
                    .timeout(REQUEST_TIMEOUT)
                    .header("Accept", "application/json")
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                throw new IOException("HTTP status " + response.statusCode());
            }
            return ServerReply.parse(response.body());
        }
    }
}
