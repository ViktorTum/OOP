package ru.nsu.tumilevich.checker;

/**
 * Result of one logical checking step.
 */
public class StepResult {
    private final String name;
    private final StepStatus status;
    private final int exitCode;
    private final String message;
    private final String output;

    /**
     * Creates step result.
     *
     * @param name step name
     * @param status step status
     * @param exitCode process exit code or -1
     * @param message short message
     * @param output command output
     */
    public StepResult(String name, StepStatus status, int exitCode, String message, String output) {
        this.name = name;
        this.status = status;
        this.exitCode = exitCode;
        this.message = message;
        this.output = output;
    }

    public static StepResult fromProcess(String name, ProcessResult result) {
        StepStatus status = result.isSuccess() ? StepStatus.SUCCESS : StepStatus.FAILED;
        return new StepResult(name, status, result.getExitCode(), result.getMessage(), result.combinedOutput());
    }

    public static StepResult skipped(String name, String reason) {
        return new StepResult(name, StepStatus.SKIPPED, -1, reason, "");
    }

    public boolean isSuccess() {
        return status == StepStatus.SUCCESS;
    }

    public String getName() {
        return name;
    }

    public StepStatus getStatus() {
        return status;
    }

    public int getExitCode() {
        return exitCode;
    }

    public String getMessage() {
        return message;
    }

    public String getOutput() {
        return output;
    }
}
