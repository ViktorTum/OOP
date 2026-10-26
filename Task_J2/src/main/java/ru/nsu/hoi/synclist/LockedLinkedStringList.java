package ru.nsu.hoi.synclist;

import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.*;

/** Односвязный список, в котором у каждой записи есть собственная блокировка. */
final class LockedLinkedStringList implements StringStorage {
    private final Node head = new Node(null); // Служебная голова, не является элементом списка.
    private final AtomicInteger size = new AtomicInteger();

    /*
     * Эти поля нужны только для получения корректного снимка при for-each.
     * Сортировщик не блокирует весь список: он захватывает максимум три соседних узла.
     */
    private final AtomicInteger activeChanges = new AtomicInteger();
    private final AtomicLong version = new AtomicLong();

    @Override
    public void addFirst(String value) {
        beginChange();
        head.lock.lock();
        try {
            Node newNode = new Node(value);
            newNode.next = head.next;
            head.next = newNode;
            size.incrementAndGet();
        } finally {
            head.lock.unlock();
            endChange();
        }
    }

    @Override
    public boolean bubbleStep(int position, long insideStepDelayMs) throws InterruptedException {
        Node previous = head;
        Node first = null;
        Node second = null;
        previous.lock.lock();

        try {
            first = previous.next;
            if (first == null) {
                return false;
            }
            first.lock.lock();

            // Доходим до нужной пары. Всегда берём блокировки слева направо.
            for (int i = 0; i < position; i++) {
                second = first.next;
                if (second == null) {
                    return false;
                }
                second.lock.lock();
                previous.lock.unlock();
                previous = first;
                first = second;
                second = null;
            }

            second = first.next;
            if (second == null) {
                return false;
            }
            second.lock.lock();

            // Это задержка внутри шага. В этот момент блокируются только три узла.
            Thread.sleep(insideStepDelayMs);

            if (first.value.compareTo(second.value) > 0) {
                // Меняются именно ссылки узлов, строки остаются в своих узлах.
                beginChange();
                try {
                    previous.next = second;
                    first.next = second.next;
                    second.next = first;
                } finally {
                    endChange();
                }
            }
            return true;
        } finally {
            if (second != null) {
                second.lock.unlock();
            }
            if (first != null) {
                first.lock.unlock();
            }
            previous.lock.unlock();
        }
    }

    @Override
    public Iterator<String> iterator() {
        return snapshot().iterator();
    }

    /** Возвращает снимок списка, который соответствует одному состоянию списка. */
    private List<String> snapshot() {
        while (true) {
            if (activeChanges.get() != 0) {
                Thread.yield();
                continue;
            }

            long startVersion = version.get();
            int expectedSize = size.get();
            ArrayList<String> result = new ArrayList<>(expectedSize);
            Node current = head;
            current.lock.lock();
            boolean allNodesRead = true;

            try {
                for (int i = 0; i < expectedSize; i++) {
                    Node next = current.next;
                    if (next == null) {
                        allNodesRead = false;
                        break;
                    }
                    next.lock.lock();
                    current.lock.unlock();
                    current = next;
                    result.add(current.value);
                }
            } finally {
                current.lock.unlock();
            }

            if (allNodesRead && activeChanges.get() == 0
                    && version.get() == startVersion && size.get() == expectedSize) {
                return result;
            }
        }
    }

    private void beginChange() {
        activeChanges.incrementAndGet();
        version.incrementAndGet();
    }

    private void endChange() {
        version.incrementAndGet();
        activeChanges.decrementAndGet();
    }

    private static final class Node {
        final String value;
        final ReentrantLock lock = new ReentrantLock();
        volatile Node next;

        Node(String value) {
            this.value = value;
        }
    }
}
