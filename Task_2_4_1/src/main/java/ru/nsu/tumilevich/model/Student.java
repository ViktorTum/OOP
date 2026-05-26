package ru.nsu.tumilevich.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Student description from a group configuration.
 */
public class Student {
    private final String fullName;
    private String github = "";
    private String repositoryUrl = "";
    private final List<String> taskIds = new ArrayList<>();

    /**
     * Creates student model.
     *
     * @param fullName full student name
     */
    public Student(String fullName) {
        this.fullName = fullName;
    }

    public String getFullName() {
        return fullName;
    }

    public String getGithub() {
        return github;
    }

    public void setGithub(String github) {
        this.github = github;
    }

    public String getRepositoryUrl() {
        return repositoryUrl;
    }

    public void setRepositoryUrl(String repositoryUrl) {
        this.repositoryUrl = repositoryUrl;
    }

    public List<String> getTaskIds() {
        return taskIds;
    }
}
