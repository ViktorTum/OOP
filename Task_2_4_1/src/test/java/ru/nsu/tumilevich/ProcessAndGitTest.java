package ru.nsu.tumilevich;

import ru.nsu.tumilevich.checker.ActivityAnalyzer;
import ru.nsu.tumilevich.checker.GitClient;
import ru.nsu.tumilevich.checker.ProcessResult;
import ru.nsu.tumilevich.checker.ProcessRunner;
import ru.nsu.tumilevich.checker.StepResult;
import ru.nsu.tumilevich.checker.StepStatus;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProcessAndGitTest {
    @TempDir
    Path tempDir;

    @Test
    void processResultNormalizesNullsAndCombinesOutput() {
        ProcessResult success = ProcessResult.success("ok");
        assertTrue(success.isSuccess());
        assertEquals(0, success.getExitCode());
        assertFalse(success.isTimedOut());
        assertEquals("ok", success.getMessage());
        assertEquals("", success.combinedOutput());

        ProcessResult failed = ProcessResult.failed("bad");
        assertFalse(failed.isSuccess());
        assertEquals("bad", failed.getMessage());

        ProcessResult stdoutOnly = new ProcessResult(0, false, "out", "", null);
        assertEquals("out", stdoutOnly.combinedOutput());
        assertEquals("", stdoutOnly.getMessage());

        ProcessResult stderrOnly = new ProcessResult(0, false, "", "err", "ok");
        assertEquals("err", stderrOnly.combinedOutput());

        ProcessResult both = new ProcessResult(0, false, "out", "err", "ok");
        assertTrue(both.combinedOutput().contains("out"));
        assertTrue(both.combinedOutput().contains("err"));

        ProcessResult timeout = new ProcessResult(0, true, null, null, null);
        assertFalse(timeout.isSuccess());
        assertTrue(timeout.isTimedOut());
    }

    @Test
    void stepResultBuildsFromProcessAndSkippedState() {
        StepResult ok = StepResult.fromProcess("build", new ProcessResult(0, false, "out", "err", "ok"));
        assertEquals("build", ok.getName());
        assertEquals(StepStatus.SUCCESS, ok.getStatus());
        assertEquals(0, ok.getExitCode());
        assertEquals("ok", ok.getMessage());
        assertTrue(ok.getOutput().contains("out"));
        assertTrue(ok.isSuccess());

        StepResult failed = StepResult.fromProcess("test", new ProcessResult(1, false, "", "err", "exit code 1"));
        assertEquals(StepStatus.FAILED, failed.getStatus());
        assertFalse(failed.isSuccess());

        StepResult skipped = StepResult.skipped("style", "build failed");
        assertEquals(StepStatus.SKIPPED, skipped.getStatus());
        assertEquals(-1, skipped.getExitCode());
        assertEquals("build failed", skipped.getMessage());
        assertEquals("", skipped.getOutput());
    }

    @Test
    void processRunnerRunsCommandsAndHandlesFailures() {
        ProcessRunner runner = new ProcessRunner();

        assertTrue(runner.runShell("", tempDir, Duration.ofSeconds(1)).isSuccess());

        ProcessResult javaVersion = runner.run(List.of("java", "-version"), null, Duration.ofSeconds(10));
        assertTrue(javaVersion.isSuccess());
        assertTrue(javaVersion.combinedOutput().toLowerCase().contains("version"));

        ProcessResult missingCommand = runner.run(List.of("command-that-does-not-exist-12345"), null,
                Duration.ofSeconds(1));
        assertFalse(missingCommand.isSuccess());
        assertEquals("cannot start process", missingCommand.getMessage());
    }

    @Test
    void gitClientClonesNewRepositoryWithBranch() {
        RecordingRunner runner = new RecordingRunner(List.of(ProcessResult.success("cloned")));
        GitClient gitClient = new GitClient(runner, Duration.ofSeconds(3));
        Path destination = tempDir.resolve("repositories").resolve("student");

        ProcessResult result = gitClient.cloneOrUpdate("https://example.com/repo.git", destination, "main");

        assertTrue(result.isSuccess());
        assertTrue(Files.isDirectory(destination.getParent()));
        assertEquals(List.of("git", "clone", "--branch", "main", "https://example.com/repo.git", destination.toString()),
                runner.commands.get(0));
    }

    @Test
    void gitClientUpdatesExistingRepositoryWithBranch() throws Exception {
        Path destination = tempDir.resolve("student");
        Files.createDirectories(destination.resolve(".git"));
        RecordingRunner runner = new RecordingRunner(List.of(
                ProcessResult.success("fetch"),
                ProcessResult.success("checkout"),
                ProcessResult.success("pull")));
        GitClient gitClient = new GitClient(runner, Duration.ofSeconds(3));

        ProcessResult result = gitClient.cloneOrUpdate("url", destination, "main");

        assertTrue(result.isSuccess());
        assertEquals(List.of("git", "-C", destination.toString(), "fetch", "--all", "--prune"), runner.commands.get(0));
        assertEquals(List.of("git", "-C", destination.toString(), "checkout", "main"), runner.commands.get(1));
        assertEquals(List.of("git", "-C", destination.toString(), "pull", "--ff-only", "origin", "main"), runner.commands.get(2));
    }

    @Test
    void gitClientUpdatesExistingRepositoryWithoutBranch() throws Exception {
        Path destination = tempDir.resolve("student");
        Files.createDirectories(destination.resolve(".git"));
        RecordingRunner runner = new RecordingRunner(List.of(
                ProcessResult.success("fetch"),
                ProcessResult.success("pull")));
        GitClient gitClient = new GitClient(runner, Duration.ofSeconds(3));

        ProcessResult result = gitClient.cloneOrUpdate("url", destination, "");

        assertTrue(result.isSuccess());
        assertEquals(List.of("git", "-C", destination.toString(), "pull", "--ff-only"), runner.commands.get(1));
    }

    @Test
    void gitClientStopsWhenFetchOrCheckoutFails() throws Exception {
        Path destination = tempDir.resolve("student");
        Files.createDirectories(destination.resolve(".git"));
        RecordingRunner fetchRunner = new RecordingRunner(List.of(ProcessResult.failed("fetch failed")));
        assertFalse(new GitClient(fetchRunner, Duration.ofSeconds(3)).cloneOrUpdate("url", destination, "main").isSuccess());
        assertEquals(1, fetchRunner.commands.size());

        RecordingRunner checkoutRunner = new RecordingRunner(List.of(
                ProcessResult.success("fetch"),
                ProcessResult.failed("checkout failed")));
        assertFalse(new GitClient(checkoutRunner, Duration.ofSeconds(3)).cloneOrUpdate("url", destination, "main").isSuccess());
        assertEquals(2, checkoutRunner.commands.size());
    }

    @Test
    void activityAnalyzerCountsCommitsAndFallsBackWithoutAuthor() {
        RecordingRunner runner = new RecordingRunner(List.of(
                ProcessResult.failed("author failed"),
                new ProcessResult(0, false, "a\nb\n\n", "", "ok")));
        ActivityAnalyzer analyzer = new ActivityAnalyzer(runner, Duration.ofSeconds(3));

        int commits = analyzer.countRecentCommits(tempDir, 30, "github-user");

        assertEquals(2, commits);
        assertTrue(runner.commands.get(0).contains("--author=github-user"));
        assertFalse(runner.commands.get(1).stream().anyMatch(arg -> arg.startsWith("--author=")));
    }

    @Test
    void activityAnalyzerReturnsZeroOnEmptyOrFailedGitOutput() {
        RecordingRunner emptyRunner = new RecordingRunner(List.of(new ProcessResult(0, false, "  \n", "", "ok")));
        assertEquals(0, new ActivityAnalyzer(emptyRunner, Duration.ofSeconds(3)).countRecentCommits(tempDir, 7, ""));

        RecordingRunner failedRunner = new RecordingRunner(List.of(ProcessResult.failed("bad"), ProcessResult.failed("bad")));
        assertEquals(0, new ActivityAnalyzer(failedRunner, Duration.ofSeconds(3)).countRecentCommits(tempDir, 7, "user"));
    }

    private static class RecordingRunner extends ProcessRunner {
        final List<List<String>> commands = new ArrayList<>();
        private final List<ProcessResult> results;
        private int index;

        RecordingRunner(List<ProcessResult> results) {
            this.results = results;
        }

        @Override
        public ProcessResult run(List<String> args, Path directory, Duration timeout) {
            commands.add(List.copyOf(args));
            if (index < results.size()) {
                return results.get(index++);
            }
            return ProcessResult.success("ok");
        }
    }
}
