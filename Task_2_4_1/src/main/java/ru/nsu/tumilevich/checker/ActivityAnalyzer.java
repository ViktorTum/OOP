package ru.nsu.tumilevich.checker;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

/**
 * Calculates engineering activity by git commits in the checked repository.
 */
public class ActivityAnalyzer {
    private final ProcessRunner processRunner;
    private final Duration timeout;

    /**
     * Creates analyzer.
     *
     * @param processRunner process runner
     * @param timeout git command timeout
     */
    public ActivityAnalyzer(ProcessRunner processRunner, Duration timeout) {
        this.processRunner = processRunner;
        this.timeout = timeout;
    }

    /**
     * Counts commits in repository for the last configured number of days.
     *
     * @param repositoryDirectory repository directory
     * @param days period in days
     * @param github optional github username used as author filter
     * @return number of commits
     */
    public int countRecentCommits(Path repositoryDirectory, int days, String github) {
        String since = days + ".days.ago";
        List<String> command;
        if (github != null && !github.isBlank()) {
            command = List.of("git", "-C", repositoryDirectory.toString(), "log", "--since=" + since,
                    "--author=" + github, "--pretty=%H");
        } else {
            command = List.of("git", "-C", repositoryDirectory.toString(), "log", "--since=" + since, "--pretty=%H");
        }
        ProcessResult result = processRunner.run(command, null, timeout);
        if (!result.isSuccess()) {
            command = List.of("git", "-C", repositoryDirectory.toString(), "log", "--since=" + since, "--pretty=%H");
            result = processRunner.run(command, null, timeout);
        }
        if (!result.isSuccess() || result.getStdout().isBlank()) {
            return 0;
        }
        return (int) result.getStdout().lines().filter(line -> !line.isBlank()).count();
    }
}
