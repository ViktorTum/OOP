package ru.nsu.tumilevich.config;

import ru.nsu.tumilevich.model.ControlPoint;
import ru.nsu.tumilevich.model.CourseTask;
import ru.nsu.tumilevich.model.Student;
import ru.nsu.tumilevich.model.StudentGroup;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Root configuration model loaded from Groovy DSL.
 */
public class Configuration {
    private final Path baseDirectory;
    private Path configPath;
    private final Map<String, CourseTask> tasks = new LinkedHashMap<>();
    private final List<StudentGroup> groups = new ArrayList<>();
    private final List<ControlPoint> controlPoints = new ArrayList<>();
    private final CheckSettings settings = new CheckSettings();

    /**
     * Creates configuration model.
     *
     * @param baseDirectory directory of configuration file
     */
    public Configuration(Path baseDirectory) {
        this.baseDirectory = baseDirectory;
    }

    public CourseTask getOrCreateTask(String id) {
        return tasks.computeIfAbsent(id, CourseTask::new);
    }

    public void validate() {
        if (tasks.isEmpty()) {
            throw new IllegalArgumentException("Configuration must contain at least one task");
        }
        if (groups.isEmpty()) {
            throw new IllegalArgumentException("Configuration must contain at least one group");
        }
        for (StudentGroup group : groups) {
            if (group.getStudents().isEmpty()) {
                throw new IllegalArgumentException("Group has no students: " + group.getName());
            }
            for (String taskId : group.getTaskIds()) {
                requireKnownTask(taskId);
            }
            for (Student student : group.getStudents()) {
                if (student.getRepositoryUrl() == null || student.getRepositoryUrl().isBlank()) {
                    throw new IllegalArgumentException("Student has no repository URL: " + student.getFullName());
                }
                for (String taskId : student.getTaskIds()) {
                    requireKnownTask(taskId);
                }
            }
        }
        for (ControlPoint point : controlPoints) {
            for (String taskId : point.getTaskIds()) {
                requireKnownTask(taskId);
            }
        }
    }

    private void requireKnownTask(String taskId) {
        if (!tasks.containsKey(taskId)) {
            throw new IllegalArgumentException("Unknown task in configuration: " + taskId);
        }
    }

    public Path resolveWorkDir() {
        Path workDir = Path.of(settings.getWorkDir());
        if (!workDir.isAbsolute() && baseDirectory != null) {
            return baseDirectory.resolve(workDir).normalize();
        }
        return workDir.normalize();
    }

    public Path getBaseDirectory() {
        return baseDirectory;
    }

    public Path getConfigPath() {
        return configPath;
    }

    public void setConfigPath(Path configPath) {
        this.configPath = configPath;
    }

    public Map<String, CourseTask> getTasks() {
        return tasks;
    }

    public List<StudentGroup> getGroups() {
        return groups;
    }

    public List<ControlPoint> getControlPoints() {
        return controlPoints;
    }

    public CheckSettings getSettings() {
        return settings;
    }
}
