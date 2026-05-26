package ru.nsu.tumilevich;

import ru.nsu.tumilevich.report.CheckReport;
import ru.nsu.tumilevich.config.Configuration;
import ru.nsu.tumilevich.model.ControlPoint;
import ru.nsu.tumilevich.model.CourseTask;
import ru.nsu.tumilevich.report.GroupReport;
import ru.nsu.tumilevich.report.HtmlReportBuilder;
import ru.nsu.tumilevich.checker.ProcessResult;
import ru.nsu.tumilevich.checker.StepResult;
import ru.nsu.tumilevich.checker.StepStatus;
import ru.nsu.tumilevich.model.Student;
import ru.nsu.tumilevich.model.StudentGroup;
import ru.nsu.tumilevich.report.StudentReport;
import ru.nsu.tumilevich.checker.TaskCheckResult;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class HtmlReportBuilderTest {
    @Test
    void buildsEscapedHtmlWithTasksControlPointsGroupsAndLogs() {
        Configuration configuration = new Configuration(Path.of("base"));
        configuration.setConfigPath(Path.of("config<bad>.groovy"));
        configuration.getSettings().setWorkDir("work");

        CourseTask task = configuration.getOrCreateTask("2_4_1");
        task.setTitle("DSL <script>");
        task.setMaxScore(4);
        task.setDeadline("2026-05-24");
        task.setDirectory("Task_2_4_1");

        ControlPoint point = new ControlPoint("КТ <1>", "2026-05-24");
        point.getTaskIds().add("2_4_1");
        configuration.getControlPoints().add(point);

        StudentGroup group = new StudentGroup("23214 & 23215");
        Student student = new Student("Иван <Иванов>");
        student.setGithub("ivan&github");
        student.setRepositoryUrl("https://example.com/repo.git?x=<bad>");
        group.getStudents().add(student);
        configuration.getGroups().add(group);

        CheckReport report = new CheckReport(configuration);
        GroupReport groupReport = new GroupReport(group);
        report.getGroups().add(groupReport);

        StudentReport studentReport = new StudentReport(student);
        studentReport.setCloneResult(new ProcessResult(0, false, "", "", "ok <cloned>"));
        studentReport.setActivityCommits(4);
        studentReport.setActivityPercent(100);
        studentReport.setActivityScore(1);
        studentReport.setTotalScore(4);
        studentReport.setMaxScore(5);
        studentReport.setGrade("4");

        TaskCheckResult taskResult = new TaskCheckResult(task);
        taskResult.setBuild(new StepResult("build", StepStatus.SUCCESS, 0, "ok", "compile ok"));
        taskResult.setJavadoc(new StepResult("javadoc", StepStatus.FAILED, 1, "bad <docs>", "x".repeat(6100)));
        taskResult.setStyle(StepResult.skipped("style", "skip style"));
        taskResult.setTests(new StepResult("tests", StepStatus.FAILED, 1, "tests failed", "failure output"));
        taskResult.setTestsPassed(2);
        taskResult.setTestsFailed(1);
        taskResult.setScore(1.5);
        studentReport.getTaskResults().put("2_4_1", taskResult);
        groupReport.getStudents().add(studentReport);

        String html = new HtmlReportBuilder().build(report);

        assertTrue(html.startsWith("<!doctype html>"));
        assertTrue(html.contains("Отчет автоматической проверки ООП"));
        assertTrue(html.contains("config&lt;bad&gt;.groovy"));
        assertTrue(html.contains("DSL &lt;script&gt;"));
        assertTrue(html.contains("КТ &lt;1&gt;"));
        assertTrue(html.contains("Группа 23214 &amp; 23215"));
        assertTrue(html.contains("Иван &lt;Иванов&gt;"));
        assertTrue(html.contains("ivan&amp;github"));
        assertTrue(html.contains("ok &lt;cloned&gt;"));
        assertTrue(html.contains("<span class=\"ok\">+</span>"));
        assertTrue(html.contains("<span class=\"fail\">-</span>"));
        assertTrue(html.contains("<span class=\"skip\">-</span>"));
        assertTrue(html.contains("<span class=\"fail\">2/1</span>"));
        assertTrue(html.contains("... output was trimmed ..."));
        assertFalse(html.contains("<script>"));
    }

    @Test
    void buildsSummaryWhenActivityIsDisabledAndTestsAreSuccessful() {
        Configuration configuration = new Configuration(Path.of("base"));
        configuration.getSettings().setActivityEnabled(false);
        CourseTask task = configuration.getOrCreateTask("id");
        StudentGroup group = new StudentGroup("g");
        configuration.getGroups().add(group);
        Student student = new Student("Student");
        group.getStudents().add(student);

        CheckReport report = new CheckReport(configuration);
        GroupReport groupReport = new GroupReport(group);
        report.getGroups().add(groupReport);
        StudentReport studentReport = new StudentReport(student);
        studentReport.setCloneResult(null);
        studentReport.setTotalScore(3);
        studentReport.setMaxScore(4);
        studentReport.setGrade("3");
        TaskCheckResult result = new TaskCheckResult(task);
        result.setTests(new StepResult("tests", StepStatus.SUCCESS, 0, "ok", null));
        result.setTestsPassed(5);
        result.setTestsFailed(0);
        result.setScore(3);
        studentReport.getTaskResults().put("id", result);
        groupReport.getStudents().add(studentReport);

        String html = new HtmlReportBuilder().build(report);

        assertTrue(html.contains("<span class=\"ok\">5/0</span>"));
        assertTrue(html.contains("<td>-</td><td>-</td>"));
        assertTrue(html.contains("3 / 4"));
    }
}
