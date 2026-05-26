package ru.nsu.tumilevich.checker;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Git command line client used to clone and update repositories.
 */
public class GitClient {
    private final ProcessRunner processRunner;
    private final Duration timeout;

    /**
     * Creates Git client.
     *
     * @param processRunner process runner
     * @param timeout git operation timeout
     */
    public GitClient(ProcessRunner processRunner, Duration timeout) {
        this.processRunner = processRunner;
        this.timeout = timeout;
    }

    /**
     * Clones repository if it is not present or updates it otherwise.
     *
     * @param repositoryUrl repository URL
     * @param destination destination directory
     * @param branch optional branch name
     * @return git operation result
     */
    public ProcessResult cloneOrUpdate(String repositoryUrl, Path destination, String branch) {
        try {
            Files.createDirectories(destination.getParent());
        } catch (IOException exception) {
            return ProcessResult.failed("cannot create work directory: " + exception.getMessage());
        }

        if (Files.isDirectory(destination.resolve(".git"))) {
            ProcessResult fetch = processRunner.run(List.of("git", "-C", destination.toString(), "fetch", "--all", "--prune"), null, timeout);
            if (!fetch.isSuccess()) {
                return fetch;
            }
            if (branch != null && !branch.isBlank()) {
                ProcessResult checkout = processRunner.run(List.of("git", "-C", destination.toString(), "checkout", branch), null, timeout);
                if (!checkout.isSuccess()) {
                    return checkout;
                }
                return processRunner.run(List.of("git", "-C", destination.toString(), "pull", "--ff-only", "origin", branch), null, timeout);
            }
            return processRunner.run(List.of("git", "-C", destination.toString(), "pull", "--ff-only"), null, timeout);
        }

        List<String> command = new ArrayList<>();
        command.add("git");
        command.add("clone");
        if (branch != null && !branch.isBlank()) {
            command.add("--branch");
            command.add(branch);
        }
        command.add(repositoryUrl);
        command.add(destination.toString());
        return processRunner.run(command, null, timeout);
    }
}
