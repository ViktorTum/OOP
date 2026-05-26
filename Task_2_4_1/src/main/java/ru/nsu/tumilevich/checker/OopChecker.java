package ru.nsu.tumilevich.checker;

import ru.nsu.tumilevich.report.CheckReport;
import ru.nsu.tumilevich.config.CheckSettings;
import ru.nsu.tumilevich.config.Configuration;
import ru.nsu.tumilevich.model.CourseTask;
import ru.nsu.tumilevich.grade.GradeConverter;
import ru.nsu.tumilevich.report.GroupReport;
import ru.nsu.tumilevich.app.Main;
import ru.nsu.tumilevich.model.Student;
import ru.nsu.tumilevich.model.StudentGroup;
import ru.nsu.tumilevich.report.StudentReport;
import ru.nsu.tumilevich.model.TaskPoints;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Main service that clones repositories, runs checks and calculates marks.
 */
public class OopChecker {
    private final Configuration configuration;
    private final ProcessRunner processRunner;
    private final TestResultReader testResultReader;
    private final GradeConverter gradeConverter;

    /**
     * Creates checker service.
     *
     * @param configuration checker configuration
     */
    public OopChecker(Configuration configuration) {
        this(configuration, new ProcessRunner(), new TestResultReader(), new GradeConverter());
    }

    /**
     * Creates checker service with injectable dependencies.
     *
     * @param configuration checker configuration
     * @param processRunner process runner used for git and Gradle commands
     * @param testResultReader reader of JUnit XML reports
     * @param gradeConverter converter of points to final marks
     */
    OopChecker(Configuration configuration,
               ProcessRunner processRunner,
               TestResultReader testResultReader,
               GradeConverter gradeConverter) {
        this.configuration = configuration;
        this.processRunner = processRunner;
        this.testResultReader = testResultReader;
        this.gradeConverter = gradeConverter;
    }

    /**
     * Executes all checks from the configuration.
     *
     * @return full check report
     */
    public CheckReport run() {
        Duration timeout = Duration.ofSeconds(configuration.getSettings().getTimeoutSeconds());
        GitClient gitClient = new GitClient(processRunner, timeout);
        ActivityAnalyzer activityAnalyzer = new ActivityAnalyzer(processRunner, timeout);
        CheckReport report = new CheckReport(configuration);

        Path workDir = configuration.resolveWorkDir();
        createDirectory(workDir);

        for (StudentGroup group : configuration.getGroups()) {
            GroupReport groupReport = new GroupReport(group);
            report.getGroups().add(groupReport);

            for (Student student : group.getStudents()) {
                StudentReport studentReport = checkStudent(group, student, workDir, gitClient, activityAnalyzer, timeout);
                groupReport.getStudents().add(studentReport);
            }
        }
        return report;
    }

    private StudentReport checkStudent(StudentGroup group,
                                       Student student,
                                       Path workDir,
                                       GitClient gitClient,
                                       ActivityAnalyzer activityAnalyzer,
                                       Duration timeout) {
        StudentReport report = new StudentReport(student);
        Path repositoryDirectory = workDir.resolve(safeName(group.getName() + "_" + student.getFullName()));
        report.setRepositoryDirectory(repositoryDirectory);

        ProcessResult cloneResult = gitClient.cloneOrUpdate(student.getRepositoryUrl(), repositoryDirectory,
                configuration.getSettings().getBranch());
        report.setCloneResult(cloneResult);

        List<String> taskIds = taskIdsFor(group, student);
        if (!cloneResult.isSuccess()) {
            for (String taskId : taskIds) {
                CourseTask task = configuration.getTasks().get(taskId);
                TaskCheckResult taskResult = new TaskCheckResult(task);
                taskResult.setBuild(StepResult.skipped("build", "repository is not available"));
                report.getTaskResults().put(taskId, taskResult);
            }
            calculateTotals(report, taskIds);
            return report;
        }

        calculateActivity(report, repositoryDirectory, activityAnalyzer);

        for (String taskId : taskIds) {
            CourseTask task = configuration.getTasks().get(taskId);
            TaskCheckResult taskResult = checkTask(repositoryDirectory, task, timeout);
            report.getTaskResults().put(taskId, taskResult);
        }

        calculateTotals(report, taskIds);
        return report;
    }

    private List<String> taskIdsFor(StudentGroup group, Student student) {
        if (!student.getTaskIds().isEmpty()) {
            return new ArrayList<>(student.getTaskIds());
        }
        if (!group.getTaskIds().isEmpty()) {
            return new ArrayList<>(group.getTaskIds());
        }
        return new ArrayList<>(configuration.getTasks().keySet());
    }

    private TaskCheckResult checkTask(Path repositoryDirectory, CourseTask task, Duration timeout) {
        TaskCheckResult result = new TaskCheckResult(task);
        Path taskDirectory = task.getDirectory() == null || task.getDirectory().isBlank()
                ? repositoryDirectory
                : repositoryDirectory.resolve(task.getDirectory()).normalize();
        result.setTaskDirectory(taskDirectory);

        if (!Files.isDirectory(taskDirectory)) {
            result.setBuild(new StepResult("build", StepStatus.FAILED, 1,
                    "task directory does not exist: " + taskDirectory, ""));
            calculateTaskScore(result);
            return result;
        }

        makeGradleWrapperExecutable(taskDirectory);

        result.setBuild(StepResult.fromProcess("build",
                processRunner.runShell(task.getBuildCommand(), taskDirectory, timeout)));
        if (!result.getBuild().isSuccess()) {
            result.setJavadoc(StepResult.skipped("javadoc", "build failed"));
            result.setStyle(StepResult.skipped("style", "build failed"));
            result.setTests(StepResult.skipped("tests", "build failed"));
            calculateTaskScore(result);
            return result;
        }

        result.setJavadoc(StepResult.fromProcess("javadoc",
                processRunner.runShell(task.getJavadocCommand(), taskDirectory, timeout)));
        result.setStyle(StepResult.fromProcess("style",
                processRunner.runShell(task.getStyleCommand(), taskDirectory, timeout)));

        if (!result.getJavadoc().isSuccess() || !result.getStyle().isSuccess()) {
            result.setTests(StepResult.skipped("tests", "documentation or style step failed"));
            calculateTaskScore(result);
            return result;
        }

        result.setTests(StepResult.fromProcess("tests",
                processRunner.runShell(task.getTestCommand(), taskDirectory, timeout)));
        TestStats stats = testResultReader.read(taskDirectory);
        result.setTestsPassed(stats.getPassed());
        result.setTestsFailed(stats.getFailed());
        calculateTaskScore(result);
        return result;
    }

    private void calculateTaskScore(TaskCheckResult result) {
        CourseTask task = result.getTask();
        TaskPoints points = task.getPoints();
        double score = 0.0;
        if (result.getBuild().isSuccess()) {
            score += points.getBuild();
        }
        if (result.getJavadoc().isSuccess()) {
            score += points.getJavadoc();
        }
        if (result.getStyle().isSuccess()) {
            score += points.getStyle();
        }
        if (result.getTests().isSuccess()) {
            score += points.getTests();
        }
        result.setScore(Math.min(task.getMaxScore(), score));
    }

    private void calculateActivity(StudentReport report, Path repositoryDirectory, ActivityAnalyzer analyzer) {
        CheckSettings settings = configuration.getSettings();
        if (!settings.isActivityEnabled()) {
            return;
        }
        int required = Math.max(1, settings.getRequiredCommitsPerMonth());
        int commits = analyzer.countRecentCommits(repositoryDirectory, settings.getActivityPeriodDays(),
                report.getStudent().getGithub());
        double percent = Math.min(100.0, commits * 100.0 / required);
        double activityScore = Math.min(settings.getActivityMaxScore(), settings.getActivityMaxScore() * commits / required);

        report.setActivityCommits(commits);
        report.setActivityPercent(percent);
        report.setActivityScore(activityScore);
    }

    private void calculateTotals(StudentReport report, List<String> taskIds) {
        double total = 0.0;
        double max = 0.0;
        for (String taskId : taskIds) {
            CourseTask task = configuration.getTasks().get(taskId);
            TaskCheckResult result = report.getTaskResults().get(taskId);
            if (task != null) {
                max += task.getMaxScore();
            }
            if (result != null) {
                total += result.getScore();
            }
        }

        CheckSettings settings = configuration.getSettings();
        if (settings.isActivityEnabled() && settings.isIncludeActivityInGrade()) {
            total += report.getActivityScore();
            max += settings.getActivityMaxScore();
        }

        report.setTotalScore(total);
        report.setMaxScore(max);
        report.setGrade(gradeConverter.grade(settings, total, max));
    }

    private void createDirectory(Path directory) {
        try {
            Files.createDirectories(directory);
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot create work directory: " + directory, exception);
        }
    }

    private void makeGradleWrapperExecutable(Path taskDirectory) {
        Path gradlew = taskDirectory.resolve("gradlew");
        if (!Files.exists(gradlew)) {
            gradlew = taskDirectory.getParent() == null ? taskDirectory.resolve("gradlew") : taskDirectory.getParent().resolve("gradlew");
        }
        if (Files.exists(gradlew)) {
            gradlew.toFile().setExecutable(true, false);
        }
    }

    private String safeName(String value) {
        return value.replaceAll("[^a-zA-Zа-яА-Я0-9._-]+", "_");
    }
}
