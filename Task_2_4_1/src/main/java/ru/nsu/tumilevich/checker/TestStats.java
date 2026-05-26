package ru.nsu.tumilevich.checker;

/**
 * Parsed JUnit test statistics.
 */
public class TestStats {
    private final int passed;
    private final int failed;

    /**
     * Creates test stats.
     *
     * @param passed passed test count
     * @param failed failed test count
     */
    public TestStats(int passed, int failed) {
        this.passed = passed;
        this.failed = failed;
    }

    public int getPassed() {
        return passed;
    }

    public int getFailed() {
        return failed;
    }
}
