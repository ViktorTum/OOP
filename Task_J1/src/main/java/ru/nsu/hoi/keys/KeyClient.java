package ru.nsu.hoi.keys;

import java.io.*;
import java.net.*;
import java.nio.file.*;

public final class KeyClient {
    private KeyClient() { }

    public static void main(String[] args) throws Exception {
        if (args.length < 3) usage();
        String host = args[0];
        int port = parsePort(args[1]);
        String name = args[2];
        byte[] encodedName = Wire.asciiName(name);
        long delaySeconds = 0;
        boolean abort = false;
        String output = name;
        for (int i = 3; i < args.length; i++) {
            switch (args[i]) {
                case "--delay" -> {
                    if (++i == args.length) usage();
                    try {
                        delaySeconds = Long.parseLong(args[i]);
                    } catch (NumberFormatException e) {
                        throw new IllegalArgumentException("Задержка должна быть целым числом", e);
                    }
                    if (delaySeconds < 0) throw new IllegalArgumentException("Задержка не может быть отрицательной");
                }
                case "--abort" -> abort = true;
                case "--output" -> {
                    if (++i == args.length) usage();
                    output = args[i];
                }
                default -> usage();
            }
        }

        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port));
            socket.getOutputStream().write(encodedName);
            socket.getOutputStream().write(0);
            socket.getOutputStream().flush();
            if (delaySeconds != 0) Thread.sleep(Math.multiplyExact(delaySeconds, 1000));
            if (abort) {
                System.out.println("Запрос отправлен. Закрываем соединение, не читая ответ.");
                return;
            }
            try (DataInputStream input = new DataInputStream(socket.getInputStream())) {
                int keyLength = input.readInt();
                int certificateLength = input.readInt();
                checkLength(keyLength, "key");
                checkLength(certificateLength, "certificate");
                byte[] privateKey = input.readNBytes(keyLength);
                byte[] certificate = input.readNBytes(certificateLength);
                if (privateKey.length != keyLength || certificate.length != certificateLength) {
                    throw new EOFException("Сервер закрыл соединение во время передачи ответа");
                }
                Path prefix = Path.of(output);
                Path keyFile = Path.of(prefix + ".key");
                Path certificateFile = Path.of(prefix + ".crt");
                Files.write(keyFile, privateKey);
                Files.write(certificateFile, certificate);
                System.out.printf("Ключ записан в %s, сертификат — в %s%n", keyFile, certificateFile);
            }
        }
    }

    private static void checkLength(int length, String what) throws IOException {
        if (length < 0 || length > Wire.MAX_RESPONSE_PART_BYTES) {
            throw new IOException("Некорректный размер " + what + ": " + length);
        }
    }

    private static int parsePort(String value) {
        try {
            int port = Integer.parseInt(value);
            if (port > 0 && port <= 65535) return port;
        } catch (NumberFormatException ignored) {
        }
        throw new IllegalArgumentException("Некорректный порт: " + value);
    }

    private static void usage() {
        throw new IllegalArgumentException(
                "Использование: KeyClient <host> <port> <name> [--delay <seconds>] [--abort] [--output <prefix>]");
    }
}
