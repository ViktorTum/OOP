package ru.nsu.hoi.synclist;

import java.io.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/**
 * Родительская нить читает строки из System.in.
 * Дочерние нити бесконечно выполняют пузырьковую сортировку.
 */
public final class SynchronizedListApp {
    private static final int MAX_PART_LENGTH = 80;

    private SynchronizedListApp() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 2 || args.length > 4) {
            printUsage();
            return;
        }

        StringStorage list = createList(args[0]);
        int sorterCount = positiveInt(args[1], "число потоков");
        long betweenStepDelay = args.length >= 3 ? nonNegativeLong(args[2], "задержка между шагами") : 1000;
        long insideStepDelay = args.length == 4 ? nonNegativeLong(args[3], "задержка внутри шага") : 1000;

        AtomicBoolean running = new AtomicBoolean(true);
        AtomicLong steps = new AtomicLong();
        ExecutorService sorters = Executors.newFixedThreadPool(sorterCount);
        for (int i = 0; i < sorterCount; i++) {
            sorters.execute(() -> sortForever(list, running, steps, betweenStepDelay, insideStepDelay));
        }

        System.out.println("Введите строку. Пустая строка выводит список. Ctrl+D завершает программу.");
        try (BufferedReader input = new BufferedReader(new InputStreamReader(System.in))) {
            String line;
            while ((line = input.readLine()) != null) {
                if (line.isEmpty()) {
                    printList(list, steps.get());
                } else {
                    addLine(list, line);
                }
            }
        } finally {
            running.set(false);
            sorters.shutdownNow();
        }
    }

    private static void sortForever(StringStorage list, AtomicBoolean running, AtomicLong steps,
                                    long betweenStepDelay, long insideStepDelay) {
        int position = 0;
        try {
            while (running.get()) {
                // В этой задержке не удерживается ни одна блокировка списка.
                Thread.sleep(betweenStepDelay);

                if (list.bubbleStep(position, insideStepDelay)) {
                    steps.incrementAndGet();
                    position++;
                } else {
                    // Пузырёк дошёл до конца: начинаем новый проход с головы.
                    position = 0;
                }
            }
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    private static void addLine(StringStorage list, String line) {
        // Добавляем куски с конца, чтобы первый кусок исходной строки оказался ближе к голове.
        for (int end = line.length(); end > 0; end -= MAX_PART_LENGTH) {
            int start = Math.max(0, end - MAX_PART_LENGTH);
            list.addFirst(line.substring(start, end));
        }
    }

    private static void printList(StringStorage list, long steps) {
        System.out.println("--- список ---");
        for (String value : list) {
            System.out.println(value);
        }
        System.out.println("Шагов сортировки: " + steps);
        System.out.println("---------------");
    }

    private static StringStorage createList(String mode) {
        return switch (mode) {
            case "linked" -> new LockedLinkedStringList();
            case "array" -> new SynchronizedArrayStringList();
            default -> throw new IllegalArgumentException("Первый аргумент: linked или array");
        };
    }

    private static int positiveInt(String text, String name) {
        try {
            int value = Integer.parseInt(text);
            if (value > 0) {
                return value;
            }
        } catch (NumberFormatException ignored) {
        }
        throw new IllegalArgumentException("Некорректное " + name + ": " + text);
    }

    private static long nonNegativeLong(String text, String name) {
        try {
            long value = Long.parseLong(text);
            if (value >= 0) {
                return value;
            }
        } catch (NumberFormatException ignored) {
        }
        throw new IllegalArgumentException("Некорректная " + name + ": " + text);
    }

    private static void printUsage() {
        System.out.println("Использование: SynchronizedListApp <linked|array> <sorter-threads> [between-delay-ms] [inside-delay-ms]");
    }
}
