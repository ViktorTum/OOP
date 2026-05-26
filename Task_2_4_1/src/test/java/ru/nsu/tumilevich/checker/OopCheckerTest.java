package ru.nsu.tumilevich.checker;

import ru.nsu.tumilevich.report.CheckReport;
import ru.nsu.tumilevich.config.Configuration;
import ru.nsu.tumilevich.model.CourseTask;
import ru.nsu.tumilevich.grade.GradeConverter;
import ru.nsu.tumilevich.model.Student;
import ru.nsu.tumilevich.model.StudentGroup;
import ru.nsu.tumilevich.report.StudentReport;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OopCheckerTest {
    @TempDir
    Path tempDir;

    @Test
    void runChecksSuccessfulTaskMissingTaskActivityAndTotals() throws Exception {
        Configuration configuration = configurationWithTwoTasks();
        ScenarioRunner runner = new ScenarioRunner(false, false, false);

        CheckReport report = new OopChecker(configuration, runner, new TestResultReader(), new GradeConverter()).run();

        StudentReport studentReport = report.getGroups().get(0).getStudents().get(0);
        assertTrue(studentReport.getCloneResult().isSuccess());
        assertEquals(2, studentReport.getActivityCommits());
        assertEquals(50.0, studentReport.getActivityPercent());
        assertEquals(0.5, studentReport.getActivityScore());
        assertEquals(4.5, studentReport.getTotalScore());
        assertEquals(9.0, studentReport.getMaxScore());
        assertEquals("2", studentReport.getGrade());

        TaskCheckResult ok = studentReport.getTaskResults().get("ok");
        assertEquals(StepStatus.SUCCESS, ok.getBuild().getStatus());
        assertEquals(StepStatus.SUCCESS, ok.getJavadoc().getStatus());
        assertEquals(StepStatus.SUCCESS, ok.getStyle().getStatus());
        assertEquals(StepStatus.SUCCESS, ok.getTests().getStatus());
        assertEquals(3, ok.getTestsPassed());
        assertEquals(0, ok.getTestsFailed());
        assertEquals(4.0, ok.getScore());

        TaskCheckResult missing = studentReport.getTaskResults().get("missing");
        assertEquals(StepStatus.FAILED, missing.getBuild().getStatus());
        assertTrue(missing.getBuild().getMessage().contains("task directory does not exist"));
        assertEquals(0.0, missing.getScore());

        assertTrue(runner.shellCommands.contains("./gradlew compileJava"));
        assertTrue(runner.shellCommands.contains("./gradlew javadoc"));
        assertTrue(runner.shellCommands.contains("./gradlew checkstyleMain"));
        assertTrue(runner.shellCommands.contains("./gradlew test"));
    }

    @Test
    void runSkipsTasksWhenCloneFails() {
        Configuration configuration = configurationWithTwoTasks();
        ScenarioRunner runner = new ScenarioRunner(true, false, false);

        CheckReport report = new OopChecker(configuration, runner, new TestResultReader(), new GradeConverter()).run();

        StudentReport studentReport = report.getGroups().get(0).getStudents().get(0);
        assertFalse(studentReport.getCloneResult().isSuccess());
        assertEquals(0.0, studentReport.getTotalScore());
        assertEquals(9.0, studentReport.getMaxScore());
        assertEquals("2", studentReport.getGrade());
        assertEquals(StepStatus.SKIPPED, studentReport.getTaskResults().get("ok").getBuild().getStatus());
        assertEquals("repository is not available", studentReport.getTaskResults().get("ok").getBuild().getMessage());
        assertTrue(runner.shellCommands.isEmpty());
    }

    @Test
    void runStopsTaskAfterBuildFailure() {
        Configuration configuration = configurationWithTwoTasks();
        ScenarioRunner runner = new ScenarioRunner(false, true, false);

        CheckReport report = new OopChecker(configuration, runner, new TestResultReader(), new GradeConverter()).run();

        TaskCheckResult ok = report.getGroups().get(0).getStudents().get(0).getTaskResults().get("ok");
        assertEquals(StepStatus.FAILED, ok.getBuild().getStatus());
        assertEquals(StepStatus.SKIPPED, ok.getJavadoc().getStatus());
        assertEquals(StepStatus.SKIPPED, ok.getStyle().getStatus());
        assertEquals(StepStatus.SKIPPED, ok.getTests().getStatus());
        assertEquals(0.0, ok.getScore());
    }

    @Test
    void runSkipsTestsWhenDocsOrStyleFail() {
        Configuration configuration = configurationWithTwoTasks();
        ScenarioRunner runner = new ScenarioRunner(false, false, true);

        CheckReport report = new OopChecker(configuration, runner, new TestResultReader(), new GradeConverter()).run();

        TaskCheckResult ok = report.getGroups().get(0).getStudents().get(0).getTaskResults().get("ok");
        assertEquals(StepStatus.SUCCESS, ok.getBuild().getStatus());
        assertEquals(StepStatus.FAILED, ok.getStyle().getStatus());
        assertEquals(StepStatus.SKIPPED, ok.getTests().getStatus());
        assertEquals("documentation or style step failed", ok.getTests().getMessage());
        assertEquals(2.0, ok.getScore());
    }

    @Test
    void runUsesStudentTasksBeforeGroupTasksAndCanIgnoreActivityInGrade() {
        Configuration configuration = configurationWithTwoTasks();
        configuration.getSettings().setIncludeActivityInGrade(false);
        configuration.getGroups().get(0).getStudents().get(0).getTaskIds().add("ok");
        ScenarioRunner runner = new ScenarioRunner(false, false, false);

        CheckReport report = new OopChecker(configuration, runner, new TestResultReader(), new GradeConverter()).run();

        StudentReport studentReport = report.getGroups().get(0).getStudents().get(0);
        assertEquals(1, studentReport.getTaskResults().size());
        assertTrue(studentReport.getTaskResults().containsKey("ok"));
        assertEquals(4.0, studentReport.getTotalScore());
        assertEquals(4.0, studentReport.getMaxScore());
        assertEquals("5", studentReport.getGrade());
    }

    @Test
    void runUsesAllConfigurationTasksWhenGroupAndStudentDoNotSpecifyTasks() {
        Configuration configuration = configurationWithTwoTasks();
        configuration.getGroups().get(0).getTaskIds().clear();
        ScenarioRunner runner = new ScenarioRunner(false, false, false);

        CheckReport report = new OopChecker(configuration, runner, new TestResultReader(), new GradeConverter()).run();

        assertEquals(2, report.getGroups().get(0).getStudents().get(0).getTaskResults().size());
    }

    @Test
    void runDoesNotCalculateActivityWhenDisabled() {
        Configuration configuration = configurationWithTwoTasks();
        configuration.getSettings().setActivityEnabled(false);
        ScenarioRunner runner = new ScenarioRunner(false, false, false);

        CheckReport report = new OopChecker(configuration, runner, new TestResultReader(), new GradeConverter()).run();

        StudentReport studentReport = report.getGroups().get(0).getStudents().get(0);
        assertEquals(0, studentReport.getActivityCommits());
        assertEquals(0.0, studentReport.getActivityScore());
        assertEquals(8.0, studentReport.getMaxScore());
    }

    private Configuration configurationWithTwoTasks() {
        Configuration configuration = new Configuration(tempDir);
        configuration.getSettings().setWorkDir("work dir with spaces");
        configuration.getSettings().setTimeoutSeconds(1);
        configuration.getSettings().setRequiredCommitsPerMonth(4);
        configuration.getSettings().setActivityMaxScore(1);
        configuration.getSettings().setBranch("main");

        CourseTask ok = configuration.getOrCreateTask("ok");
        ok.setDirectory("Task_OK");
        ok.setMaxScore(4);

        CourseTask missing = configuration.getOrCreateTask("missing");
        missing.setDirectory("Missing_Task");
        missing.setMaxScore(4);

        StudentGroup group = new StudentGroup("Group 1");
        group.getTaskIds().add("ok");
        group.getTaskIds().add("missing");
        Student student = new Student("Student One");
        student.setGithub("student-gh");
        student.setRepositoryUrl("https://example.com/student.git");
        group.getStudents().add(student);
        configuration.getGroups().add(group);
        return configuration;
    }

    private static class ScenarioRunner extends ProcessRunner {
        private final boolean cloneFails;
        private final boolean buildFails;
        private final boolean styleFails;
        private final List<String> shellCommands = new ArrayList<>();

        ScenarioRunner(boolean cloneFails, boolean buildFails, boolean styleFails) {
            this.cloneFails = cloneFails;
            this.buildFails = buildFails;
            this.styleFails = styleFails;
        }

        @Override
        public ProcessResult run(List<String> args, Path directory, Duration timeout) {
            if (args.size() >= 2 && "git".equals(args.get(0)) && "clone".equals(args.get(1))) {
                Path destination = Path.of(args.get(args.size() - 1));
                if (!cloneFails) {
                    createSuccessfulRepository(destination);
                    return ProcessResult.success("cloned");
                }
                return ProcessResult.failed("clone failed");
            }
            if (args.size() >= 3 && args.contains("log")) {
                return new ProcessResult(0, false, "commit1\ncommit2\n", "", "ok");
            }
            return ProcessResult.success("ok");
        }

        @Override
        public ProcessResult runShell(String command, Path directory, Duration timeout) {
            shellCommands.add(command);
            if (command.contains("compileJava") && buildFails) {
                return ProcessResult.failed("build failed");
            }
            if (command.contains("checkstyle") && styleFails) {
                return ProcessResult.failed("style failed");
            }
            if (command.contains("test")) {
                writeTestReport(directory);
            }
            return ProcessResult.success("ok");
        }

        private void createSuccessfulRepository(Path destination) {
            try {
                Files.createDirectories(destination.resolve("Task_OK"));
                Files.createFile(destination.resolve("gradlew"));
            } catch (IOException exception) {
                throw new IllegalStateException(exception);
            }
        }

        private void writeTestReport(Path directory) {
            try {
                Path results = directory.resolve("build").resolve("test-results").resolve("test");
                Files.createDirectories(results);
                Files.writeString(results.resolve("TEST-ok.xml"),
                        "<testsuite tests=\"3\" failures=\"0\" errors=\"0\"></testsuite>");
            } catch (IOException exception) {
                throw new IllegalStateException(exception);
            }
        }
    }
}
