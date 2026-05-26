package ru.nsu.tumilevich.config;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Global application settings.
 */
public class CheckSettings {
    private String workDir = ".oop-checker-work";
    private String branch;
    private long timeoutSeconds = 180;
    private boolean activityEnabled = true;
    private int activityPeriodDays = 30;
    private int requiredCommitsPerMonth = 4;
    private double activityMaxScore = 1.0;
    private boolean includeActivityInGrade = true;
    private final Map<Integer, Double> gradeThresholds = new LinkedHashMap<>();

    /**
     * Creates settings with default grade thresholds.
     */
    public CheckSettings() {
        gradeThresholds.put(5, 85.0);
        gradeThresholds.put(4, 70.0);
        gradeThresholds.put(3, 55.0);
    }

    public String getWorkDir() {
        return workDir;
    }

    public void setWorkDir(String workDir) {
        this.workDir = workDir;
    }

    public String getBranch() {
        return branch;
    }

    public void setBranch(String branch) {
        this.branch = branch;
    }

    public long getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(long timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public boolean isActivityEnabled() {
        return activityEnabled;
    }

    public void setActivityEnabled(boolean activityEnabled) {
        this.activityEnabled = activityEnabled;
    }

    public int getActivityPeriodDays() {
        return activityPeriodDays;
    }

    public void setActivityPeriodDays(int activityPeriodDays) {
        this.activityPeriodDays = activityPeriodDays;
    }

    public int getRequiredCommitsPerMonth() {
        return requiredCommitsPerMonth;
    }

    public void setRequiredCommitsPerMonth(int requiredCommitsPerMonth) {
        this.requiredCommitsPerMonth = requiredCommitsPerMonth;
    }

    public double getActivityMaxScore() {
        return activityMaxScore;
    }

    public void setActivityMaxScore(double activityMaxScore) {
        this.activityMaxScore = activityMaxScore;
    }

    public boolean isIncludeActivityInGrade() {
        return includeActivityInGrade;
    }

    public void setIncludeActivityInGrade(boolean includeActivityInGrade) {
        this.includeActivityInGrade = includeActivityInGrade;
    }

    public Map<Integer, Double> getGradeThresholds() {
        return gradeThresholds;
    }
}
