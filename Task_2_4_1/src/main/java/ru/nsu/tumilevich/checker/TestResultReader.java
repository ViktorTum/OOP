package ru.nsu.tumilevich.checker;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

/**
 * Reads Gradle JUnit XML reports and counts passed and failed tests.
 */
public class TestResultReader {
    /**
     * Reads test statistics from build/test-results directory.
     *
     * @param taskDirectory checked task directory
     * @return parsed statistics, or zero statistics when reports were not found
     */
    public TestStats read(Path taskDirectory) {
        Path results = taskDirectory.resolve("build").resolve("test-results");
        if (!Files.exists(results)) {
            return new TestStats(0, 0);
        }

        int tests = 0;
        int failed = 0;
        try (Stream<Path> paths = Files.walk(results)) {
            for (Path path : paths.filter(Files::isRegularFile)
                    .filter(file -> file.getFileName().toString().endsWith(".xml"))
                    .toList()) {
                Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(path.toFile());
                NodeList suites = document.getElementsByTagName("testsuite");
                for (int i = 0; i < suites.getLength(); i++) {
                    Element suite = (Element) suites.item(i);
                    tests += getInt(suite, "tests");
                    failed += getInt(suite, "failures") + getInt(suite, "errors");
                }
            }
        } catch (Exception ignored) {
            return new TestStats(0, 0);
        }
        return new TestStats(Math.max(0, tests - failed), failed);
    }

    private static int getInt(Element element, String attribute) {
        String value = element.getAttribute(attribute);
        if (value == null || value.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            return 0;
        }
    }
}
