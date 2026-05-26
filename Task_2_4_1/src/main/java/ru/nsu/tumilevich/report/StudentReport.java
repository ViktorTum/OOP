package ru.nsu.tumilevich.report;

import ru.nsu.tumilevich.checker.ProcessResult;
import ru.nsu.tumilevich.model.Student;
import ru.nsu.tumilevich.checker.TaskCheckResult;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Checker result for one student.
 */
public class StudentReport {
    private final Student student;
    private Path repositoryDirectory;
    private ProcessResult cloneResult;
    private int activityCommits;
    private double activityPercent;
    private double activityScore;
    private double totalScore;
    private double maxScore;
    private String grade = "-";
    private final Map<String, TaskCheckResult> taskResults = new LinkedHashMap<>();

    /**
     * Creates student report.
     *
     * @param student source student
     */
    public StudentReport(Student student) {
        this.student = student;
    }

    public Student getStudent() {
        return student;
    }

    public Path getRepositoryDirectory() {
        return repositoryDirectory;
    }

    public void setRepositoryDirectory(Path repositoryDirectory) {
        this.repositoryDirectory = repositoryDirectory;
    }

    public ProcessResult getCloneResult() {
        return cloneResult;
    }

    public void setCloneResult(ProcessResult cloneResult) {
        this.cloneResult = cloneResult;
    }

    public int getActivityCommits() {
        return activityCommits;
    }

    public void setActivityCommits(int activityCommits) {
        this.activityCommits = activityCommits;
    }

    public double getActivityPercent() {
        return activityPercent;
    }

    public void setActivityPercent(double activityPercent) {
        this.activityPercent = activityPercent;
    }

    public double getActivityScore() {
        return activityScore;
    }

    public void setActivityScore(double activityScore) {
        this.activityScore = activityScore;
    }

    public double getTotalScore() {
        return totalScore;
    }

    public void setTotalScore(double totalScore) {
        this.totalScore = totalScore;
    }

    public double getMaxScore() {
        return maxScore;
    }

    public void setMaxScore(double maxScore) {
        this.maxScore = maxScore;
    }

    public String getGrade() {
        return grade;
    }

    public void setGrade(String grade) {
        this.grade = grade;
    }

    public Map<String, TaskCheckResult> getTaskResults() {
        return taskResults;
    }
}
