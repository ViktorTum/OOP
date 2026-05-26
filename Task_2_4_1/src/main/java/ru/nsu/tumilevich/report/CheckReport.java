package ru.nsu.tumilevich.report;

import ru.nsu.tumilevich.config.Configuration;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Full checker execution result.
 */
public class CheckReport {
    private final Configuration configuration;
    private final LocalDateTime createdAt = LocalDateTime.now();
    private final List<GroupReport> groups = new ArrayList<>();

    /**
     * Creates report for a configuration.
     *
     * @param configuration source configuration
     */
    public CheckReport(Configuration configuration) {
        this.configuration = configuration;
    }

    public Configuration getConfiguration() {
        return configuration;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<GroupReport> getGroups() {
        return groups;
    }
}
