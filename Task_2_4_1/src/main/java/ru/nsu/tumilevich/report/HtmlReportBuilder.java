package ru.nsu.tumilevich.report;

import ru.nsu.tumilevich.config.Configuration;
import ru.nsu.tumilevich.model.ControlPoint;
import ru.nsu.tumilevich.model.CourseTask;
import ru.nsu.tumilevich.checker.ProcessResult;
import ru.nsu.tumilevich.checker.StepResult;
import ru.nsu.tumilevich.checker.StepStatus;
import ru.nsu.tumilevich.model.StudentGroup;
import ru.nsu.tumilevich.checker.TaskCheckResult;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Builds HTML report printed to standard output.
 */
public class HtmlReportBuilder {
    /**
     * Converts checker report to an HTML document.
     *
     * @param report source report
     * @return HTML text
     */
    public String build(CheckReport report) {
        StringBuilder html = new StringBuilder();
        html.append("<!doctype html>\n<html lang=\"ru\">\n<head>\n");
        html.append("<meta charset=\"UTF-8\">\n");
        html.append("<title>OOP checker report</title>\n");
        html.append("<style>")
                .append("body{font-family:Arial,sans-serif;margin:24px;}")
                .append("table{border-collapse:collapse;margin:12px 0;width:100%;}")
                .append("th,td{border:1px solid #444;padding:6px 8px;vertical-align:top;}")
                .append("th{background:#eee;}")
                .append(".ok{color:#087f23;font-weight:bold;}")
                .append(".fail{color:#b00020;font-weight:bold;}")
                .append(".skip{color:#666;}")
                .append("pre{white-space:pre-wrap;max-height:260px;overflow:auto;background:#f7f7f7;padding:8px;}")
                .append("</style>\n");
        html.append("</head>\n<body>\n");

        appendHeader(html, report);
        appendTasks(html, report.getConfiguration());
        appendControlPoints(html, report.getConfiguration());
        appendGroups(html, report);

        html.append("</body>\n</html>\n");
        return html.toString();
    }

    private void appendHeader(StringBuilder html, CheckReport report) {
        html.append("<h1>Отчет автоматической проверки ООП</h1>\n");
        html.append("<p><b>Дата запуска:</b> ").append(escape(report.getCreatedAt().toString())).append("</p>\n");
        if (report.getConfiguration().getConfigPath() != null) {
            html.append("<p><b>Файл конфигурации:</b> ")
                    .append(escape(report.getConfiguration().getConfigPath().toString()))
                    .append("</p>\n");
        }
        html.append("<p><b>Рабочая директория:</b> ")
                .append(escape(report.getConfiguration().resolveWorkDir().toString()))
                .append("</p>\n");
    }

    private void appendTasks(StringBuilder html, Configuration configuration) {
        html.append("<h2>Задачи</h2>\n");
        html.append("<table><tr><th>ID</th><th>Название</th><th>Макс. балл</th><th>Дедлайн</th><th>Папка</th></tr>\n");
        for (CourseTask task : configuration.getTasks().values()) {
            html.append("<tr>")
                    .append(cell(task.getId()))
                    .append(cell(task.getTitle()))
                    .append(cell(score(task.getMaxScore())))
                    .append(cell(task.getDeadline()))
                    .append(cell(task.getDirectory()))
                    .append("</tr>\n");
        }
        html.append("</table>\n");
    }

    private void appendControlPoints(StringBuilder html, Configuration configuration) {
        if (configuration.getControlPoints().isEmpty()) {
            return;
        }
        html.append("<h2>Контрольные точки</h2>\n");
        html.append("<table><tr><th>Название</th><th>Дата</th><th>Задачи</th></tr>\n");
        for (ControlPoint point : configuration.getControlPoints()) {
            html.append("<tr>")
                    .append(cell(point.getName()))
                    .append(cell(point.getDate()))
                    .append(cell(String.join(", ", point.getTaskIds())))
                    .append("</tr>\n");
        }
        html.append("</table>\n");
    }

    private void appendGroups(StringBuilder html, CheckReport report) {
        for (GroupReport groupReport : report.getGroups()) {
            StudentGroup group = groupReport.getGroup();
            html.append("<h2>Группа ").append(escape(group.getName())).append("</h2>\n");
            appendStudentsInfo(html, groupReport);
            appendTaskTables(html, groupReport);
            appendSummary(html, report.getConfiguration(), groupReport);
        }
    }

    private void appendStudentsInfo(StringBuilder html, GroupReport groupReport) {
        html.append("<h3>Студенты и репозитории</h3>\n");
        html.append("<table><tr><th>Студент</th><th>GitHub</th><th>Репозиторий</th><th>Статус git</th></tr>\n");
        for (StudentReport studentReport : groupReport.getStudents()) {
            ProcessResult git = studentReport.getCloneResult();
            html.append("<tr>")
                    .append(cell(studentReport.getStudent().getFullName()))
                    .append(cell(studentReport.getStudent().getGithub()))
                    .append(cell(studentReport.getStudent().getRepositoryUrl()))
                    .append(cell(git == null ? "-" : git.getMessage()))
                    .append("</tr>\n");
        }
        html.append("</table>\n");
    }

    private void appendTaskTables(StringBuilder html, GroupReport groupReport) {
        List<String> taskIds = groupReport.getStudents().stream()
                .flatMap(student -> student.getTaskResults().keySet().stream())
                .distinct()
                .toList();
        for (String taskId : taskIds) {
            CourseTask task = groupReport.getStudents().stream()
                    .map(student -> student.getTaskResults().get(taskId))
                    .filter(result -> result != null)
                    .map(TaskCheckResult::getTask)
                    .findFirst()
                    .orElse(null);
            html.append("<h3>Лабораторная ").append(escape(task == null ? taskId : task.getDisplayName())).append("</h3>\n");
            html.append("<table><tr><th>Студент</th><th>Сборка</th><th>Документация</th><th>Style guide</th>")
                    .append("<th>Тесты</th><th>Общий балл</th><th>Логи</th></tr>\n");
            for (StudentReport studentReport : groupReport.getStudents()) {
                TaskCheckResult result = studentReport.getTaskResults().get(taskId);
                if (result == null) {
                    continue;
                }
                html.append("<tr>")
                        .append(cell(studentReport.getStudent().getFullName()))
                        .append(statusCell(result.getBuild()))
                        .append(statusCell(result.getJavadoc()))
                        .append(statusCell(result.getStyle()))
                        .append(rawCell(testsText(result)))
                        .append(cell(score(result.getScore())))
                        .append(rawCell(details(result)))
                        .append("</tr>\n");
            }
            html.append("</table>\n");
        }
    }

    private void appendSummary(StringBuilder html, Configuration configuration, GroupReport groupReport) {
        html.append("<h3>Общая статистика группы ").append(escape(groupReport.getGroup().getName())).append("</h3>\n");
        html.append("<table><tr><th>Студент</th>");
        List<String> taskIds = groupReport.getStudents().stream()
                .flatMap(student -> student.getTaskResults().keySet().stream())
                .distinct()
                .collect(Collectors.toList());
        for (String taskId : taskIds) {
            html.append("<th>").append(escape(taskId)).append("</th>");
        }
        html.append("<th>Сумма</th><th>Активность</th><th>Доп. балл</th><th>Оценка</th></tr>\n");

        for (StudentReport studentReport : groupReport.getStudents()) {
            html.append("<tr>").append(cell(studentReport.getStudent().getFullName()));
            for (String taskId : taskIds) {
                TaskCheckResult result = studentReport.getTaskResults().get(taskId);
                html.append(cell(result == null ? "-" : score(result.getScore())));
            }
            html.append(cell(score(studentReport.getTotalScore()) + " / " + score(studentReport.getMaxScore())));
            if (configuration.getSettings().isActivityEnabled()) {
                html.append(cell(score(studentReport.getActivityPercent()) + "% (" + studentReport.getActivityCommits() + " commit)"));
                html.append(cell(score(studentReport.getActivityScore())));
            } else {
                html.append(cell("-")).append(cell("-"));
            }
            html.append(cell(studentReport.getGrade())).append("</tr>\n");
        }
        html.append("</table>\n");
    }

    private String testsText(TaskCheckResult result) {
        if (result.getTests().getStatus() == StepStatus.SKIPPED) {
            return "<span class=\"skip\">-</span>";
        }
        String status = result.getTests().isSuccess() ? "ok" : "fail";
        return "<span class=\"" + status + "\">" + result.getTestsPassed() + "/" + result.getTestsFailed() + "</span>";
    }

    private String details(TaskCheckResult result) {
        StringBuilder logs = new StringBuilder();
        appendLog(logs, "Сборка", result.getBuild());
        appendLog(logs, "Документация", result.getJavadoc());
        appendLog(logs, "Style guide", result.getStyle());
        appendLog(logs, "Тесты", result.getTests());
        return logs.toString();
    }

    private void appendLog(StringBuilder html, String title, StepResult result) {
        html.append("<details><summary>")
                .append(escape(title))
                .append(": ")
                .append(escape(result.getMessage()))
                .append("</summary><pre>")
                .append(escape(trim(result.getOutput(), 6000)))
                .append("</pre></details>");
    }

    private String statusCell(StepResult result) {
        if (result.getStatus() == StepStatus.SUCCESS) {
            return "<td><span class=\"ok\">+</span></td>";
        }
        if (result.getStatus() == StepStatus.SKIPPED) {
            return "<td><span class=\"skip\">-</span></td>";
        }
        return "<td><span class=\"fail\">-</span></td>";
    }

    private String cell(String value) {
        return "<td>" + escape(value == null ? "" : value) + "</td>";
    }

    private String rawCell(String html) {
        return "<td>" + (html == null ? "" : html) + "</td>";
    }

    private String score(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.00001) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format(Locale.US, "%.2f", value);
    }

    private String escape(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private String trim(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        if (value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength) + "\n... output was trimmed ...";
    }
}
