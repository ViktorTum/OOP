package ru.nsu.tumilevich;

import ru.nsu.tumilevich.checker.TestResultReader;
import ru.nsu.tumilevich.checker.TestStats;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TestResultReaderTest {
    @TempDir
    Path tempDir;

    @Test
    void returnsZeroWhenResultsDirectoryIsMissing() {
        TestStats stats = new TestResultReader().read(tempDir);

        assertEquals(0, stats.getPassed());
        assertEquals(0, stats.getFailed());
    }

    @Test
    void readsGradleJUnitXmlReports() throws Exception {
        Path results = tempDir.resolve("build").resolve("test-results").resolve("test");
        Files.createDirectories(results.resolve("nested"));
        Files.writeString(results.resolve("TEST-one.xml"), """
                <testsuite tests="5" failures="1" errors="1" skipped="0"></testsuite>
                """);
        Files.writeString(results.resolve("nested").resolve("TEST-two.xml"), """
                <testsuites>
                    <testsuite tests="3" failures="0" errors="0"></testsuite>
                </testsuites>
                """);
        Files.writeString(results.resolve("not-result.txt"), "ignored");

        TestStats stats = new TestResultReader().read(tempDir);

        assertEquals(6, stats.getPassed());
        assertEquals(2, stats.getFailed());
    }

    @Test
    void invalidXmlReturnsZeroInsteadOfThrowing() throws Exception {
        Path results = tempDir.resolve("build").resolve("test-results");
        Files.createDirectories(results);
        Files.writeString(results.resolve("TEST-bad.xml"), "<not closed");

        TestStats stats = new TestResultReader().read(tempDir);

        assertEquals(0, stats.getPassed());
        assertEquals(0, stats.getFailed());
    }

    @Test
    void invalidNumericAttributesAreTreatedAsZero() throws Exception {
        Path results = tempDir.resolve("build").resolve("test-results");
        Files.createDirectories(results);
        Files.writeString(results.resolve("TEST-bad-number.xml"), """
                <testsuite tests="NaN" failures="" errors="x"></testsuite>
                """);

        TestStats stats = new TestResultReader().read(tempDir);

        assertEquals(0, stats.getPassed());
        assertEquals(0, stats.getFailed());
    }
}
