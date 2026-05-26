package ru.nsu.tumilevich;

import ru.nsu.tumilevich.config.ConfigLoader;
import ru.nsu.tumilevich.config.Configuration;
import ru.nsu.tumilevich.model.ControlPoint;
import ru.nsu.tumilevich.model.Student;
import ru.nsu.tumilevich.model.StudentGroup;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ConfigLoaderTest {
    @TempDir
    Path tempDir;

    @Test
    void loadsFullGroovyConfiguration() throws Exception {
        Path config = tempDir.resolve("checker.groovy");
        Files.writeString(config, """
                checker {
                    settings {
                        workDir '.work'
                        branch 'main'
                        timeoutSeconds 5
                        activityEnabled true
                        activityPeriodDays 10
                        requiredCommitsPerMonth 2
                        activityMaxScore 1.5
                        includeActivityInGrade true
                        grade 5, 90
                        grades([4: 75, 3: 50])
                    }
                    task('2_1_1') {
                        title 'Prime numbers'
                        maxScore 4
                        deadline '2026-05-24'
                        dir 'Task_2_1_1'
                        buildCommand './gradlew compileJava'
                        javadocCommand './gradlew javadoc'
                        styleCommand './gradlew checkstyleMain'
                        testCommand './gradlew test'
                        points {
                            build 1
                            javadoc 1
                            style 1
                            tests 1
                        }
                    }
                    group('23214') {
                        tasks '2_1_1'
                        student('Student A') {
                            github 'student-a'
                            repo 'https://github.com/student-a/oop.git'
                        }
                    }
                    controlPoint('cp1', '2026-05-24') {
                        tasks '2_1_1'
                    }
                }
                """);

        Configuration configuration = new ConfigLoader().load(config);

        assertEquals(config, configuration.getConfigPath());
        assertEquals(tempDir.resolve(".work").normalize(), configuration.resolveWorkDir());
        assertEquals("main", configuration.getSettings().getBranch());
        assertEquals(1, configuration.getTasks().size());
        assertEquals("Prime numbers", configuration.getTasks().get("2_1_1").getTitle());
        assertEquals(1, configuration.getGroups().size());
        assertEquals("Student A", configuration.getGroups().get(0).getStudents().get(0).getFullName());
        assertEquals(1, configuration.getControlPoints().size());
    }

    @Test
    void failsWhenConfigFileDoesNotExist() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new ConfigLoader().load(tempDir.resolve("missing.groovy")));
        assertTrue(exception.getMessage().contains("does not exist"));
    }

    @Test
    void validateRequiresAtLeastOneTask() {
        Configuration configuration = new Configuration(tempDir);
        assertThrows(IllegalArgumentException.class, configuration::validate);
    }

    @Test
    void validateRequiresAtLeastOneGroup() {
        Configuration configuration = new Configuration(tempDir);
        configuration.getOrCreateTask("task");
        assertThrows(IllegalArgumentException.class, configuration::validate);
    }

    @Test
    void validateRequiresStudentsInGroup() {
        Configuration configuration = new Configuration(tempDir);
        configuration.getOrCreateTask("task");
        configuration.getGroups().add(new StudentGroup("empty"));
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, configuration::validate);
        assertTrue(exception.getMessage().contains("no students"));
    }

    @Test
    void validateRequiresKnownTaskInGroupStudentAndControlPoint() {
        Configuration groupConfiguration = validBaseConfiguration();
        groupConfiguration.getGroups().get(0).getTaskIds().add("missing");
        assertThrows(IllegalArgumentException.class, groupConfiguration::validate);

        Configuration studentConfiguration = validBaseConfiguration();
        studentConfiguration.getGroups().get(0).getStudents().get(0).getTaskIds().add("missing");
        assertThrows(IllegalArgumentException.class, studentConfiguration::validate);

        Configuration pointConfiguration = validBaseConfiguration();
        ControlPoint point = new ControlPoint("cp", "date");
        point.getTaskIds().add("missing");
        pointConfiguration.getControlPoints().add(point);
        assertThrows(IllegalArgumentException.class, pointConfiguration::validate);
    }

    @Test
    void validateRequiresRepositoryUrl() {
        Configuration configuration = new Configuration(tempDir);
        configuration.getOrCreateTask("task");
        StudentGroup group = new StudentGroup("group");
        group.getStudents().add(new Student("Student"));
        configuration.getGroups().add(group);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, configuration::validate);
        assertTrue(exception.getMessage().contains("no repository URL"));
    }

    @Test
    void resolveWorkDirKeepsAbsolutePath() {
        Configuration configuration = new Configuration(tempDir);
        Path absolute = tempDir.resolve("absolute-work").toAbsolutePath();
        configuration.getSettings().setWorkDir(absolute.toString());

        assertEquals(absolute.normalize(), configuration.resolveWorkDir());
    }

    private Configuration validBaseConfiguration() {
        Configuration configuration = new Configuration(tempDir);
        configuration.getOrCreateTask("task");
        StudentGroup group = new StudentGroup("group");
        group.getTaskIds().add("task");
        Student student = new Student("Student");
        student.setRepositoryUrl("https://example.com/repo.git");
        group.getStudents().add(student);
        configuration.getGroups().add(group);
        return configuration;
    }
}
