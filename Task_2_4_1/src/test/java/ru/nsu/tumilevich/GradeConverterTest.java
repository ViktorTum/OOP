package ru.nsu.tumilevich;

import ru.nsu.tumilevich.config.CheckSettings;
import ru.nsu.tumilevich.grade.GradeConverter;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GradeConverterTest {
    @Test
    void convertsScoresUsingDefaultThresholds() {
        GradeConverter converter = new GradeConverter();
        CheckSettings settings = new CheckSettings();

        assertEquals("-", converter.grade(settings, 1, 0));
        assertEquals("5", converter.grade(settings, 85, 100));
        assertEquals("4", converter.grade(settings, 70, 100));
        assertEquals("3", converter.grade(settings, 55, 100));
        assertEquals("2", converter.grade(settings, 54.9, 100));
    }

    @Test
    void convertsScoresUsingCustomUnsortedThresholds() {
        GradeConverter converter = new GradeConverter();
        CheckSettings settings = new CheckSettings();
        settings.getGradeThresholds().clear();
        settings.getGradeThresholds().put(3, 40.0);
        settings.getGradeThresholds().put(5, 80.0);
        settings.getGradeThresholds().put(4, 60.0);

        assertEquals("5", converter.grade(settings, 8, 10));
        assertEquals("4", converter.grade(settings, 6, 10));
        assertEquals("3", converter.grade(settings, 4, 10));
        assertEquals("2", converter.grade(settings, 3, 10));
    }
}
