package ru.nsu.tumilevich;

import ru.nsu.tumilevich.report.CheckReport;
import ru.nsu.tumilevich.config.CheckSettings;
import ru.nsu.tumilevich.dsl.ConfigDsl;
import ru.nsu.tumilevich.config.Configuration;
import ru.nsu.tumilevich.model.ControlPoint;
import ru.nsu.tumilevich.dsl.ControlPointDsl;
import ru.nsu.tumilevich.model.CourseTask;
import ru.nsu.tumilevich.dsl.GroupDsl;
import ru.nsu.tumilevich.report.GroupReport;
import ru.nsu.tumilevich.dsl.PointsDsl;
import ru.nsu.tumilevich.checker.ProcessResult;
import ru.nsu.tumilevich.dsl.SettingsDsl;
import ru.nsu.tumilevich.checker.StepResult;
import ru.nsu.tumilevich.checker.StepStatus;
import ru.nsu.tumilevich.model.Student;
import ru.nsu.tumilevich.dsl.StudentDsl;
import ru.nsu.tumilevich.model.StudentGroup;
import ru.nsu.tumilevich.report.StudentReport;
import ru.nsu.tumilevich.checker.TaskCheckResult;
import ru.nsu.tumilevich.dsl.TaskDsl;

import groovy.lang.Closure;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ModelAndDslTest {
    @Test
    void checkSettingsContainsDefaultsAndSetters() {
        CheckSettings settings = new CheckSettings();

        assertEquals(".oop-checker-work", settings.getWorkDir());
        assertEquals(180, settings.getTimeoutSeconds());
        assertTrue(settings.isActivityEnabled());
        assertEquals(30, settings.getActivityPeriodDays());
        assertEquals(4, settings.getRequiredCommitsPerMonth());
        assertEquals(1.0, settings.getActivityMaxScore());
        assertTrue(settings.isIncludeActivityInGrade());
        assertEquals(Map.of(5, 85.0, 4, 70.0, 3, 55.0), settings.getGradeThresholds());

        settings.setWorkDir("work");
        settings.setBranch("main");
        settings.setTimeoutSeconds(7);
        settings.setActivityEnabled(false);
        settings.setActivityPeriodDays(14);
        settings.setRequiredCommitsPerMonth(3);
        settings.setActivityMaxScore(2.5);
        settings.setIncludeActivityInGrade(false);

        assertEquals("work", settings.getWorkDir());
        assertEquals("main", settings.getBranch());
        assertEquals(7, settings.getTimeoutSeconds());
        assertFalse(settings.isActivityEnabled());
        assertEquals(14, settings.getActivityPeriodDays());
        assertEquals(3, settings.getRequiredCommitsPerMonth());
        assertEquals(2.5, settings.getActivityMaxScore());
        assertFalse(settings.isIncludeActivityInGrade());
    }

    @Test
    void taskModelAndPointsWork() {
        CourseTask task = new CourseTask("2_4_1");
        assertEquals("2_4_1", task.getDisplayName());
        assertEquals("./gradlew compileJava", task.getBuildCommand());
        assertEquals("./gradlew javadoc", task.getJavadocCommand());
        assertEquals("./gradlew checkstyleMain", task.getStyleCommand());
        assertEquals("./gradlew test", task.getTestCommand());

        task.setTitle("DSL");
        task.setMaxScore(7.5);
        task.setDeadline("2026-05-24");
        task.setDirectory(null);
        task.setBuildCommand("build");
        task.setJavadocCommand("docs");
        task.setStyleCommand("style");
        task.setTestCommand("test");

        assertEquals("2_4_1 (DSL)", task.getDisplayName());
        assertEquals(7.5, task.getMaxScore());
        assertEquals("2026-05-24", task.getDeadline());
        assertEquals("", task.getDirectory());
        assertEquals("build", task.getBuildCommand());
        assertEquals("docs", task.getJavadocCommand());
        assertEquals("style", task.getStyleCommand());
        assertEquals("test", task.getTestCommand());

        task.getPoints().setBuild(0.5);
        task.getPoints().setJavadoc(0.25);
        task.getPoints().setStyle(0.75);
        task.getPoints().setTests(3.0);
        assertEquals(0.5, task.getPoints().getBuild());
        assertEquals(0.25, task.getPoints().getJavadoc());
        assertEquals(0.75, task.getPoints().getStyle());
        assertEquals(3.0, task.getPoints().getTests());
    }

    @Test
    void dslObjectsFillModels() {
        Configuration configuration = new Configuration(Path.of("base"));
        ConfigDsl dsl = new ConfigDsl(Path.of("base"));

        dsl.settings(closure(delegate -> {
            SettingsDsl settings = (SettingsDsl) delegate;
            settings.workDir("work");
            settings.branch("dev");
            settings.timeoutSeconds(11);
            settings.activityEnabled(false);
            settings.activityPeriodDays(15);
            settings.requiredCommitsPerMonth(8);
            settings.activityMaxScore(2);
            settings.includeActivityInGrade(false);
            settings.grade(5, 90);
            settings.grades(Map.of("4", "75", 3, 50));
        }));

        dsl.task("2_1_1", closure(delegate -> {
            TaskDsl task = (TaskDsl) delegate;
            task.name("Prime numbers");
            task.maxScore(5);
            task.deadline("tomorrow");
            task.path("Task_2_1_1");
            task.compileCommand("compile");
            task.docsCommand("docs");
            task.checkstyleCommand("style");
            task.testCommand("test");
            task.points(closure(pointsDelegate -> {
                PointsDsl points = (PointsDsl) pointsDelegate;
                points.compile(1);
                points.docs(1);
                points.checkstyle(1);
                points.test(2);
            }));
        }));

        dsl.group("23214", closure(delegate -> {
            GroupDsl group = (GroupDsl) delegate;
            group.check("2_1_1");
            group.student("Ivan", closure(studentDelegate -> {
                StudentDsl student = (StudentDsl) studentDelegate;
                student.github("ivan-gh");
                student.repository("https://example.com/repo.git");
                student.task("2_1_1");
                student.tasks("2_4_1");
            }));
        }));

        dsl.checkpoint("first", "2026-01-01", closure(delegate -> {
            ((ControlPointDsl) delegate).tasks("2_1_1", "2_4_1");
        }));

        CheckSettings settings = dsl.getConfiguration().getSettings();
        assertEquals("work", settings.getWorkDir());
        assertEquals("dev", settings.getBranch());
        assertEquals(11, settings.getTimeoutSeconds());
        assertFalse(settings.isActivityEnabled());
        assertEquals(15, settings.getActivityPeriodDays());
        assertEquals(8, settings.getRequiredCommitsPerMonth());
        assertEquals(2.0, settings.getActivityMaxScore());
        assertFalse(settings.isIncludeActivityInGrade());
        assertEquals(90.0, settings.getGradeThresholds().get(5).doubleValue());
        assertEquals(75.0, settings.getGradeThresholds().get(4).doubleValue());
        assertEquals(50.0, settings.getGradeThresholds().get(3).doubleValue());

        CourseTask task = dsl.getConfiguration().getTasks().get("2_1_1");
        assertEquals("Prime numbers", task.getTitle());
        assertEquals(5.0, task.getMaxScore());
        assertEquals("tomorrow", task.getDeadline());
        assertEquals("Task_2_1_1", task.getDirectory());
        assertEquals("compile", task.getBuildCommand());
        assertEquals("docs", task.getJavadocCommand());
        assertEquals("style", task.getStyleCommand());
        assertEquals("test", task.getTestCommand());
        assertEquals(2.0, task.getPoints().getTests());

        StudentGroup group = dsl.getConfiguration().getGroups().get(0);
        assertEquals("23214", group.getName());
        assertEquals("2_1_1", group.getTaskIds().get(0));
        assertEquals("Ivan", group.getStudents().get(0).getFullName());
        assertEquals("ivan-gh", group.getStudents().get(0).getGithub());
        assertEquals("https://example.com/repo.git", group.getStudents().get(0).getRepositoryUrl());
        assertEquals(2, group.getStudents().get(0).getTaskIds().size());

        ControlPoint point = dsl.getConfiguration().getControlPoints().get(0);
        assertEquals("first", point.getName());
        assertEquals("2026-01-01", point.getDate());
        assertEquals(2, point.getTaskIds().size());

        assertNotNull(configuration);
    }

    @Test
    void reportsStoreAllMutableFields() {
        Configuration configuration = new Configuration(Path.of("base"));
        CheckReport checkReport = new CheckReport(configuration);
        assertSame(configuration, checkReport.getConfiguration());
        assertNotNull(checkReport.getCreatedAt());
        assertTrue(checkReport.getGroups().isEmpty());

        StudentGroup group = new StudentGroup("g");
        GroupReport groupReport = new GroupReport(group);
        assertSame(group, groupReport.getGroup());
        assertTrue(groupReport.getStudents().isEmpty());

        Student student = new Student("Student");
        StudentReport studentReport = new StudentReport(student);
        studentReport.setRepositoryDirectory(Path.of("repo"));
        ProcessResult clone = ProcessResult.success("ok");
        studentReport.setCloneResult(clone);
        studentReport.setActivityCommits(3);
        studentReport.setActivityPercent(75);
        studentReport.setActivityScore(0.75);
        studentReport.setTotalScore(4.75);
        studentReport.setMaxScore(5);
        studentReport.setGrade("5");

        assertSame(student, studentReport.getStudent());
        assertEquals(Path.of("repo"), studentReport.getRepositoryDirectory());
        assertSame(clone, studentReport.getCloneResult());
        assertEquals(3, studentReport.getActivityCommits());
        assertEquals(75, studentReport.getActivityPercent());
        assertEquals(0.75, studentReport.getActivityScore());
        assertEquals(4.75, studentReport.getTotalScore());
        assertEquals(5, studentReport.getMaxScore());
        assertEquals("5", studentReport.getGrade());
        assertTrue(studentReport.getTaskResults().isEmpty());

        CourseTask task = new CourseTask("id");
        TaskCheckResult taskResult = new TaskCheckResult(task);
        taskResult.setTaskDirectory(Path.of("task"));
        taskResult.setBuild(StepResult.fromProcess("build", ProcessResult.success("ok")));
        taskResult.setJavadoc(StepResult.skipped("javadoc", "skip"));
        taskResult.setStyle(new StepResult("style", StepStatus.FAILED, 2, "bad", "out"));
        taskResult.setTests(StepResult.fromProcess("tests", new ProcessResult(0, false, "out", "", "ok")));
        taskResult.setTestsPassed(10);
        taskResult.setTestsFailed(1);
        taskResult.setScore(2.5);

        assertSame(task, taskResult.getTask());
        assertEquals(Path.of("task"), taskResult.getTaskDirectory());
        assertTrue(taskResult.getBuild().isSuccess());
        assertEquals(StepStatus.SKIPPED, taskResult.getJavadoc().getStatus());
        assertEquals(StepStatus.FAILED, taskResult.getStyle().getStatus());
        assertEquals(10, taskResult.getTestsPassed());
        assertEquals(1, taskResult.getTestsFailed());
        assertEquals(2.5, taskResult.getScore());
    }

    private static Closure<Void> closure(java.util.function.Consumer<Object> action) {
        return new Closure<Void>(null) {
            public Void doCall() {
                action.accept(getDelegate());
                return null;
            }
        };
    }
}
