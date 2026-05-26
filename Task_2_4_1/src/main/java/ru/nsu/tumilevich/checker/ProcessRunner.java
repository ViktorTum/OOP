package ru.nsu.tumilevich.checker;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Runs external commands with timeout and captured output.
 */
public class ProcessRunner {
    /**
     * Runs shell command in a working directory.
     *
     * @param command command line for bash or cmd
     * @param directory working directory
     * @param timeout command timeout
     * @return process result
     */
    public ProcessResult runShell(String command, Path directory, Duration timeout) {
        if (command == null || command.isBlank()) {
            return ProcessResult.success("empty command");
        }

        List<String> args = new ArrayList<>();
        if (isWindows()) {
            args.add("cmd.exe");
            args.add("/c");
            args.add(command);
        } else {
            args.add("bash");
            args.add("-lc");
            args.add(command);
        }
        return run(args, directory, timeout);
    }

    /**
     * Runs a command without shell expansion.
     *
     * @param args command and arguments
     * @param directory working directory
     * @param timeout command timeout
     * @return process result
     */
    public ProcessResult run(List<String> args, Path directory, Duration timeout) {
        ProcessBuilder builder = new ProcessBuilder(args);
        if (directory != null) {
            builder.directory(directory.toFile());
        }

        ExecutorService outputPool = Executors.newFixedThreadPool(2);
        try {
            Process process = builder.start();
            Future<String> stdout = outputPool.submit(() -> readAll(process.getInputStream()));
            Future<String> stderr = outputPool.submit(() -> readAll(process.getErrorStream()));

            boolean finished = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                return new ProcessResult(-1, true, getFuture(stdout), getFuture(stderr), "timeout after " + timeout.toSeconds() + " seconds");
            }

            int exitCode = process.exitValue();
            String message = exitCode == 0 ? "ok" : "exit code " + exitCode;
            return new ProcessResult(exitCode, false, getFuture(stdout), getFuture(stderr), message);
        } catch (IOException exception) {
            return new ProcessResult(1, false, "", exception.getMessage(), "cannot start process");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return new ProcessResult(1, false, "", exception.getMessage(), "interrupted");
        } finally {
            outputPool.shutdownNow();
        }
    }

    private static String readAll(java.io.InputStream inputStream) throws IOException {
        return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
    }

    private static String getFuture(Future<String> future) {
        try {
            return future.get(1, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return "";
        } catch (ExecutionException | java.util.concurrent.TimeoutException exception) {
            return "";
        }
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }
}
