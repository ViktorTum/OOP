package ru.nsu.tumilevich.dsl;

import ru.nsu.tumilevich.config.CheckSettings;

import java.util.Map;

/**
 * Groovy DSL object for global checker settings.
 */
public class SettingsDsl {
    private final CheckSettings settings;

    /**
     * Creates settings DSL object.
     *
     * @param settings mutable settings model
     */
    public SettingsDsl(CheckSettings settings) {
        this.settings = settings;
    }

    public void workDir(String value) {
        settings.setWorkDir(value);
    }

    public void branch(String value) {
        settings.setBranch(value);
    }

    public void timeoutSeconds(Number value) {
        settings.setTimeoutSeconds(value.longValue());
    }

    public void activityEnabled(boolean value) {
        settings.setActivityEnabled(value);
    }

    public void activityPeriodDays(Number value) {
        settings.setActivityPeriodDays(value.intValue());
    }

    public void requiredCommitsPerMonth(Number value) {
        settings.setRequiredCommitsPerMonth(value.intValue());
    }

    public void activityMaxScore(Number value) {
        settings.setActivityMaxScore(value.doubleValue());
    }

    public void includeActivityInGrade(boolean value) {
        settings.setIncludeActivityInGrade(value);
    }

    public void grade(Number mark, Number percent) {
        settings.getGradeThresholds().put(mark.intValue(), percent.doubleValue());
    }

    public void grades(Map<?, ?> values) {
        for (Map.Entry<?, ?> entry : values.entrySet()) {
            int mark = Integer.parseInt(entry.getKey().toString());
            double percent = Double.parseDouble(entry.getValue().toString());
            settings.getGradeThresholds().put(mark, percent);
        }
    }
}
