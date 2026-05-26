package ru.nsu.tumilevich.app;

import ru.nsu.tumilevich.report.CheckReport;
import ru.nsu.tumilevich.config.ConfigLoader;
import ru.nsu.tumilevich.config.Configuration;
import ru.nsu.tumilevich.report.HtmlReportBuilder;
import ru.nsu.tumilevich.checker.OopChecker;

import java.nio.file.Path;

/**
 * Entry point of the OOP checker console application.
 */
public final class Main {
    private static final String DEFAULT_CONFIG = "oop-checker.groovy";

    private Main() {
    }

    /**
     * Starts the application.
     *
     * @param args command line arguments: test [config-file]
     */
    public static void main(String[] args) {
        if (args.length == 0 || "help".equals(args[0]) || "--help".equals(args[0])) {
            printUsage();
            return;
        }

        String command = args[0];
        if (!"test".equals(command)) {
            System.err.println("Unknown command: " + command);
            printUsage();
            System.exit(2);
            return;
        }

        Path configPath = Path.of(args.length >= 2 ? args[1] : DEFAULT_CONFIG).toAbsolutePath().normalize();
        try {
            Configuration configuration = new ConfigLoader().load(configPath);
            CheckReport report = new OopChecker(configuration).run();
            System.out.println(new HtmlReportBuilder().build(report));
        } catch (Exception exception) {
            System.err.println("Checker failed: " + exception.getMessage());
            exception.printStackTrace(System.err);
            System.exit(1);
        }
    }

    private static void printUsage() {
        System.out.println("Usage:");
        System.out.println("  oop-checker test [oop-checker.groovy]");
        System.out.println("  ./gradlew run --args=\"test oop-checker.groovy\" > report.html");
    }
}
