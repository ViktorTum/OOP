package ru.nsu.hoi.synclist;

import java.util.*;

/** Вариант задания со стандартным ArrayList и общей блокировкой списка. */
final class SynchronizedArrayStringList implements StringStorage {
    private final List<String> values = Collections.synchronizedList(new ArrayList<>());

    @Override
    public void addFirst(String value) {
        synchronized (values) {
            values.add(0, value);
        }
    }

    @Override
    public boolean bubbleStep(int position, long insideStepDelayMs) throws InterruptedException {
        synchronized (values) {
            if (position + 1 >= values.size()) {
                return false;
            }

            // В библиотечном варианте на время шага блокируется весь ArrayList.
            Thread.sleep(insideStepDelayMs);

            String first = values.get(position);
            String second = values.get(position + 1);
            if (first.compareTo(second) > 0) {
                values.set(position, second);
                values.set(position + 1, first);
            }
            return true;
        }
    }

    @Override
    public Iterator<String> iterator() {
        synchronized (values) {
            return new ArrayList<>(values).iterator();
        }
    }
}
