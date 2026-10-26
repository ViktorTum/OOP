package ru.nsu.hoi.spider;

import java.util.*;

/** JSON-ответ сервера: сообщение и список следующих путей. */
record ServerReply(String message, List<String> successors) {
    static ServerReply parse(String json) {
        JsonReader reader = new JsonReader(json);
        reader.expect('{');

        String message = null;
        List<String> successors = null;
        while (!reader.tryRead('}')) {
            String fieldName = reader.readString();
            reader.expect(':');

            switch (fieldName) {
                case "message" -> message = reader.readString();
                case "successors" -> successors = reader.readStringArray();
                default -> reader.skipValue();
            }

            if (reader.tryRead(',')) {
                // Допускаем завершающую запятую из примера в формулировке задания.
                if (reader.tryRead('}')) {
                    break;
                }
            } else {
                reader.expect('}');
                break;
            }
        }

        reader.expectEnd();
        if (message == null || successors == null) {
            throw new IllegalArgumentException("В JSON нет поля message или successors");
        }
        return new ServerReply(message, successors);
    }

    /** Небольшой JSON-разборщик: нужен только для формата ответа задания. */
    private static final class JsonReader {
        private final String text;
        private int position;

        JsonReader(String text) {
            this.text = text;
        }

        List<String> readStringArray() {
            expect('[');
            ArrayList<String> result = new ArrayList<>();
            if (tryRead(']')) {
                return result;
            }
            while (true) {
                result.add(readString());
                if (tryRead(']')) {
                    return result;
                }
                expect(',');
                if (tryRead(']')) {
                    return result;
                }
            }
        }

        String readString() {
            expect('"');
            StringBuilder result = new StringBuilder();
            while (position < text.length()) {
                char symbol = text.charAt(position++);
                if (symbol == '"') {
                    return result.toString();
                }
                if (symbol != '\\') {
                    result.append(symbol);
                    continue;
                }

                if (position == text.length()) {
                    throw error("Незаконченная escape-последовательность");
                }
                char escaped = text.charAt(position++);
                switch (escaped) {
                    case '"', '\\', '/' -> result.append(escaped);
                    case 'b' -> result.append('\b');
                    case 'f' -> result.append('\f');
                    case 'n' -> result.append('\n');
                    case 'r' -> result.append('\r');
                    case 't' -> result.append('\t');
                    case 'u' -> result.append(readUnicode());
                    default -> throw error("Неизвестная escape-последовательность");
                }
            }
            throw error("Незакрытая строка");
        }

        void skipValue() {
            skipSpaces();
            if (position == text.length()) {
                throw error("Ожидалось JSON-значение");
            }
            char first = text.charAt(position);
            if (first == '"') {
                readString();
            } else if (first == '[') {
                skipContainer('[', ']');
            } else if (first == '{') {
                skipContainer('{', '}');
            } else {
                while (position < text.length() && ",]} \t\r\n".indexOf(text.charAt(position)) < 0) {
                    position++;
                }
            }
        }

        private void skipContainer(char open, char close) {
            expect(open);
            int level = 1;
            while (level > 0) {
                if (position == text.length()) {
                    throw error("Незакрытый контейнер");
                }
                char symbol = text.charAt(position++);
                if (symbol == '"') {
                    position--;
                    readString();
                } else if (symbol == open) {
                    level++;
                } else if (symbol == close) {
                    level--;
                }
            }
        }

        private char readUnicode() {
            if (position + 4 > text.length()) {
                throw error("Неполный unicode-символ");
            }
            String hex = text.substring(position, position + 4);
            position += 4;
            try {
                return (char) Integer.parseInt(hex, 16);
            } catch (NumberFormatException e) {
                throw error("Некорректный unicode-символ");
            }
        }

        boolean tryRead(char expected) {
            skipSpaces();
            if (position < text.length() && text.charAt(position) == expected) {
                position++;
                return true;
            }
            return false;
        }

        void expect(char expected) {
            if (!tryRead(expected)) {
                throw error("Ожидался символ '" + expected + "'");
            }
        }

        void expectEnd() {
            skipSpaces();
            if (position != text.length()) {
                throw error("Лишние символы после JSON");
            }
        }

        private void skipSpaces() {
            while (position < text.length() && Character.isWhitespace(text.charAt(position))) {
                position++;
            }
        }

        private IllegalArgumentException error(String message) {
            return new IllegalArgumentException(message + " в позиции " + position);
        }
    }
}
