package ru.nsu.tumilevich.checker;

/**
 * Result of an external process execution.
 */
public class ProcessResult {
    private final int exitCode;
    private final boolean timedOut;
    private final String stdout;
    private final String stderr;
    private final String message;

    /**
     * Creates process result.
     *
     * @param exitCode exit code
     * @param timedOut true when command was killed by timeout
     * @param stdout standard output
     * @param stderr standard error
     * @param message short message
     */
    public ProcessResult(int exitCode, boolean timedOut, String stdout, String stderr, String message) {
        this.exitCode = exitCode;
        this.timedOut = timedOut;
        this.stdout = stdout == null ? "" : stdout;
        this.stderr = stderr == null ? "" : stderr;
        this.message = message == null ? "" : message;
    }

    public static ProcessResult success(String message) {
        return new ProcessResult(0, false, "", "", message);
    }

    public static ProcessResult failed(String message) {
        return new ProcessResult(1, false, "", "", message);
    }

    public boolean isSuccess() {
        return exitCode == 0 && !timedOut;
    }

    public int getExitCode() {
        return exitCode;
    }

    public boolean isTimedOut() {
        return timedOut;
    }

    public String getStdout() {
        return stdout;
    }

    public String getStderr() {
        return stderr;
    }

    public String getMessage() {
        return message;
    }

    public String combinedOutput() {
        if (stderr.isBlank()) {
            return stdout;
        }
        if (stdout.isBlank()) {
            return stderr;
        }
        return stdout + System.lineSeparator() + stderr;
    }
}
