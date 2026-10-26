package ru.nsu.hoi.keys;

import java.nio.*;
import java.nio.charset.StandardCharsets;

final class Wire {
    static final int MAX_NAME_BYTES = 4 * 1024;
    static final int MAX_RESPONSE_PART_BYTES = 32 * 1024 * 1024;

    private Wire() { }

    static byte[] asciiName(String name) {
        if (name.isEmpty() || name.length() > MAX_NAME_BYTES) {
            throw new IllegalArgumentException("Имя должно содержать от 1 до " + MAX_NAME_BYTES + " символов");
        }
        byte[] bytes = name.getBytes(StandardCharsets.US_ASCII);
        if (!name.equals(new String(bytes, StandardCharsets.US_ASCII)) || name.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("Имя должно быть ASCII-строкой без нулевого байта");
        }
        return bytes;
    }

    static ByteBuffer response(byte[] privateKey, byte[] certificate) {
        if (privateKey.length > MAX_RESPONSE_PART_BYTES || certificate.length > MAX_RESPONSE_PART_BYTES) {
            throw new IllegalArgumentException("Слишком большой ответ");
        }
        return ByteBuffer.allocate(8 + privateKey.length + certificate.length)
                .putInt(privateKey.length).putInt(certificate.length)
                .put(privateKey).put(certificate).flip();
    }
}

