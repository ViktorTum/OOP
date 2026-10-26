package ru.nsu.hoi.synclist;

/** Общий интерфейс для собственной и библиотечной реализации списка. */
interface StringStorage extends Iterable<String> {
    void addFirst(String value);

    /**
     * Делает один шаг пузырька для пары с указанной позицией.
     *
     * @return true, если пара существовала и сравнение было сделано;
     *         false, если список закончился.
     */
    boolean bubbleStep(int position, long insideStepDelayMs) throws InterruptedException;
}
