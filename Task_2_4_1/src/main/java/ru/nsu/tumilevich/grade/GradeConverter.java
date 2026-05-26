package ru.nsu.tumilevich.grade;

import ru.nsu.tumilevich.config.CheckSettings;

import java.util.Comparator;

/**
 * Converts scores to marks by configured percentage thresholds.
 */
public class GradeConverter {
    /**
     * Calculates mark.
     *
     * @param settings checker settings
     * @param score current score
     * @param maxScore maximum score
     * @return mark string
     */
    public String grade(CheckSettings settings, double score, double maxScore) {
        if (maxScore <= 0.0) {
            return "-";
        }
        double percent = score * 100.0 / maxScore;
        return settings.getGradeThresholds().entrySet().stream()
                .sorted(Comparator.<java.util.Map.Entry<Integer, Double>>comparingDouble(java.util.Map.Entry::getValue).reversed())
                .filter(entry -> percent >= entry.getValue())
                .map(entry -> String.valueOf(entry.getKey()))
                .findFirst()
                .orElse("2");
    }
}
