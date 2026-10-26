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
        private final Set<String> visitedPaths = ConcurrentHashMap.newKeySet();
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
            if (!visitedPaths.add(path)) {
                return; // Один и тот же путь может встретиться у нескольких ресурсов.
            }

            pendingRequests.register();
            workers.submit(() -> {
                try {
                    ServerReply reply = load(path);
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

        private ServerReply load(String path) throws IOException, InterruptedException {
            URI requestUri = serverUri.resolve(path);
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
