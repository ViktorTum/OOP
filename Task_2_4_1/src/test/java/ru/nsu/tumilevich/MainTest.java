package ru.nsu.tumilevich;

import ru.nsu.tumilevich.app.Main;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertTrue;

class MainTest {
    @Test
    void mainPrintsUsageForEmptyArgsAndHelp() {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
            Main.main(new String[]{});
            Main.main(new String[]{"help"});
            Main.main(new String[]{"--help"});
        } finally {
            System.setOut(originalOut);
        }

        String text = output.toString(StandardCharsets.UTF_8);
        assertTrue(text.contains("Usage:"));
        assertTrue(text.contains("oop-checker test"));
    }
}
