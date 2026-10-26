package ru.nsu.hoi.keys;

import java.io.*;
import java.math.BigInteger;
import java.net.*;
import java.nio.*;
import java.nio.channels.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.security.spec.*;
import java.time.*;
import java.time.temporal.*;
import java.util.*;
import java.util.concurrent.*;
import org.bouncycastle.asn1.x500.*;
import org.bouncycastle.asn1.x509.*;
import org.bouncycastle.cert.*;
import org.bouncycastle.jce.provider.*;
import org.bouncycastle.operator.*;
import org.bouncycastle.operator.jcajce.*;

public final class KeyServer {
    private static final SecureRandom RANDOM = new SecureRandom();

    // Одно имя соответствует одному результату, даже пока он ещё создаётся.
    private final Map<String, CompletableFuture<KeyMaterial>> keys = new ConcurrentHashMap<>();
    private final BlockingQueue<GenerationTask> generationQueue = new LinkedBlockingQueue<>();
    private final BlockingQueue<ClientAnswer> answerQueue = new LinkedBlockingQueue<>();

    private final ExecutorService generatorPool;
    private final int threadCount;
    private final PrivateKey signingKey;
    private final X500Name issuerName;
    private final String signatureAlgorithm;

    private volatile boolean running = true;
    private Selector selector;

    public static void main(String[] args) throws Exception {
        if (args.length < 4 || args.length > 5) {
            System.err.println("Использование: KeyServer <port> <threads> <signing-key-file> <issuer-DN> [signature-algorithm]");
            return;
        }

        int port = readPort(args[0]);
        int threadCount = readPositiveNumber(args[1], "число потоков");
        String signatureAlgorithm = args.length == 5 ? args[4] : "SHA512withRSA";

        Security.addProvider(new BouncyCastleProvider());
        PrivateKey signingKey = readSigningKey(Path.of(args[2]));
        KeyServer server = new KeyServer(threadCount, signingKey, args[3], signatureAlgorithm);

        // Ctrl+C сначала вызывает stop(), затем основной цикл нормально завершается.
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
        server.start(port);
    }

    private KeyServer(int threadCount, PrivateKey signingKey, String issuerName, String signatureAlgorithm) {
        this.threadCount = threadCount;
        this.generatorPool = Executors.newFixedThreadPool(threadCount);
        this.signingKey = signingKey;
        this.issuerName = new X500Name(issuerName);
        this.signatureAlgorithm = signatureAlgorithm;
    }

    // ==================== Запуск и сеть ====================

    private void start(int port) throws IOException {
        for (int i = 0; i < threadCount; i++) {
            generatorPool.execute(this::generationLoop);
        }

        try (Selector newSelector = Selector.open();
             ServerSocketChannel serverChannel = ServerSocketChannel.open()) {
            selector = newSelector;
            serverChannel.configureBlocking(false);
            serverChannel.bind(new InetSocketAddress("0.0.0.0", port));
            serverChannel.register(selector, SelectionKey.OP_ACCEPT);

            System.out.printf("Сервер запущен на порту %d, потоков генерации: %d%n", port, threadCount);

            while (running) {
                enableWritingForReadyAnswers();
                selector.select(1000);
                enableWritingForReadyAnswers();

                Iterator<SelectionKey> selectedKeys = selector.selectedKeys().iterator();
                while (selectedKeys.hasNext()) {
                    SelectionKey key = selectedKeys.next();
                    selectedKeys.remove();

                    if (!key.isValid()) {
                        continue;
                    }

                    try {
                        if (key.isAcceptable()) {
                            acceptClients(serverChannel);
                        }
                        if (key.isReadable()) {
                            readClientName(key);
                        }
                        if (key.isWritable()) {
                            writeAnswer(key);
                        }
                    } catch (IOException | CancelledKeyException e) {
                        closeClient(key);
                    }
                }
            }
        } finally {
            generatorPool.shutdownNow();
            try {
                generatorPool.awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void acceptClients(ServerSocketChannel serverChannel) throws IOException {
        SocketChannel clientChannel;
        while ((clientChannel = serverChannel.accept()) != null) {
            clientChannel.configureBlocking(false);
            clientChannel.register(selector, SelectionKey.OP_READ, new Client(clientChannel));
        }
    }

    private void readClientName(SelectionKey key) throws IOException {
        Client client = (Client) key.attachment();
        int count = client.channel.read(client.nameBytes);

        if (count < 0) {
            throw new EOFException();
        }
        if (count == 0 || client.requestReceived) {
            return;
        }

        int zeroBytePosition = findZeroByte(client.nameBytes);
        if (zeroBytePosition == -1) {
            if (!client.nameBytes.hasRemaining()) {
                throw new IOException("Слишком длинное имя");
            }
            return;
        }

        String name = new String(client.nameBytes.array(), 0, zeroBytePosition, StandardCharsets.US_ASCII);
        try {
            Wire.asciiName(name);
        } catch (IllegalArgumentException e) {
            throw new IOException(e);
        }

        client.requestReceived = true;
        key.interestOps(0);
        requestKey(name, client);
    }

    private int findZeroByte(ByteBuffer buffer) {
        for (int i = 0; i < buffer.position(); i++) {
            if (buffer.get(i) == 0) {
                return i;
            }
        }
        return -1;
    }

    private void requestKey(String name, Client client) {
        CompletableFuture<KeyMaterial> newFuture = new CompletableFuture<>();
        CompletableFuture<KeyMaterial> result = keys.putIfAbsent(name, newFuture);

        if (result == null) {
            result = newFuture;
            generationQueue.add(new GenerationTask(name, result));
        }

        // Callback не пишет в сокет: он только передаёт результат сетевому потоку.
        result.whenComplete((material, error) -> {
            answerQueue.add(new ClientAnswer(client, material, error));
            selector.wakeup();
        });
    }

    private void enableWritingForReadyAnswers() {
        ClientAnswer answer;
        while ((answer = answerQueue.poll()) != null) {
            SelectionKey key = answer.client.channel.keyFor(selector);
            if (key == null || !key.isValid()) {
                continue; // Клиент успел отключиться.
            }

            if (answer.error != null) {
                System.err.println("Ошибка генерации: " + answer.error);
                closeClient(key);
                continue;
            }

            answer.client.answerBytes = Wire.response(answer.material.privateKey, answer.material.certificate);
            key.interestOps(SelectionKey.OP_WRITE);
        }
    }

    private void writeAnswer(SelectionKey key) throws IOException {
        Client client = (Client) key.attachment();
        client.channel.write(client.answerBytes);

        if (!client.answerBytes.hasRemaining()) {
            closeClient(key);
        }
    }

    private void closeClient(SelectionKey key) {
        try {
            key.channel().close();
        } catch (IOException ignored) {
        }
        key.cancel();
    }

    private void stop() {
        running = false;
        if (selector != null) {
            selector.wakeup();
        }
    }

    // ==================== Генерация ключей ====================

    private void generationLoop() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                GenerationTask task = generationQueue.take();
                try {
                    task.result.complete(createKeyAndCertificate(task.name));
                } catch (Exception e) {
                    keys.remove(task.name, task.result);
                    task.result.completeExceptionally(e);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private KeyMaterial createKeyAndCertificate(String name) throws Exception {
        KeyPairGenerator keyGenerator = KeyPairGenerator.getInstance("RSA");
        keyGenerator.initialize(8192);
        KeyPair keyPair = keyGenerator.generateKeyPair();

        Instant now = Instant.now();
        X509v3CertificateBuilder certificateBuilder = new X509v3CertificateBuilder(
                issuerName,
                new BigInteger(160, RANDOM),
                Date.from(now.minus(1, ChronoUnit.MINUTES)),
                Date.from(now.plus(3650, ChronoUnit.DAYS)),
                createSubjectName(name),
                SubjectPublicKeyInfo.getInstance(keyPair.getPublic().getEncoded())
        );

        ContentSigner signer = new JcaContentSignerBuilder(signatureAlgorithm)
                .setProvider("BC")
                .build(signingKey);
        X509CertificateHolder certificate = certificateBuilder.build(signer);

        return new KeyMaterial(keyPair.getPrivate().getEncoded(), certificate.getEncoded());
    }

    private static X500Name createSubjectName(String name) {
        // Имя клиента кладём в CN; специальные символы X.500 надо экранировать.
        StringBuilder subject = new StringBuilder("CN=");
        for (int i = 0; i < name.length(); i++) {
            char symbol = name.charAt(i);
            boolean spaceAtEdge = symbol == ' ' && (i == 0 || i == name.length() - 1);
            if (",+\"\\<>;=".indexOf(symbol) >= 0 || spaceAtEdge || (symbol == '#' && i == 0)) {
                subject.append('\\');
            }
            subject.append(symbol);
        }
        return new X500Name(subject.toString());
    }

    // ==================== Вспомогательные методы ====================

    private static int readPort(String text) {
        int port = readPositiveNumber(text, "порт");
        if (port > 65535) {
            throw new IllegalArgumentException("Некорректный порт: " + text);
        }
        return port;
    }

    private static int readPositiveNumber(String text, String what) {
        try {
            int number = Integer.parseInt(text);
            if (number > 0) {
                return number;
            }
        } catch (NumberFormatException ignored) {
        }
        throw new IllegalArgumentException("Некорректное значение (" + what + "): " + text);
    }

    private static PrivateKey readSigningKey(Path file) throws Exception {
        byte[] fileBytes = Files.readAllBytes(file);
        String text = new String(fileBytes, StandardCharsets.US_ASCII);

        byte[] derBytes;
        if (text.contains("-----BEGIN")) {
            String base64 = text.replaceAll("-----[^-]+-----", "").replaceAll("\\s", "");
            derBytes = Base64.getDecoder().decode(base64);
        } else {
            derBytes = fileBytes;
        }

        PKCS8EncodedKeySpec specification = new PKCS8EncodedKeySpec(derBytes);
        return KeyFactory.getInstance("RSA").generatePrivate(specification);
    }

    // ==================== Данные, которые передаются между потоками ====================

    private static class Client {
        final SocketChannel channel;
        final ByteBuffer nameBytes = ByteBuffer.allocate(Wire.MAX_NAME_BYTES);
        ByteBuffer answerBytes;
        boolean requestReceived;

        Client(SocketChannel channel) {
            this.channel = channel;
        }
    }

    private static class KeyMaterial {
        final byte[] privateKey;
        final byte[] certificate;

        KeyMaterial(byte[] privateKey, byte[] certificate) {
            this.privateKey = privateKey;
            this.certificate = certificate;
        }
    }

    private static class GenerationTask {
        final String name;
        final CompletableFuture<KeyMaterial> result;

        GenerationTask(String name, CompletableFuture<KeyMaterial> result) {
            this.name = name;
            this.result = result;
        }
    }

    private static class ClientAnswer {
        final Client client;
        final KeyMaterial material;
        final Throwable error;

        ClientAnswer(Client client, KeyMaterial material, Throwable error) {
            this.client = client;
            this.material = material;
            this.error = error;
        }
    }
}
