package com.nightcode.tools;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

@Component
@AllArgsConstructor
public class Bash implements Tool {

    private static final int TIMEOUT_SECONDS = 120;
    private static final int MAX_OUTPUT_BYTES = 20_000;
    private static final long MAX_FILE_BYTES = 100_000_000;

    private final ObjectMapper objectMapper;

    @Override
    public String name() {
        return "bash";
    }

    @Override
    public String description() {
        return "Run a bash command in the project folder and return its exit code and output. "
                + "Use it to compile, run tests or run programs. "
                + "Each command starts in the project folder, can't ask for input, and is stopped after "
                + TIMEOUT_SECONDS + " seconds.";
    }

    @Override
    public JsonNode inputSchema() {
        return objectMapper.readTree("""
                {
                  "type": "object",
                  "properties": {
                    "command": {
                      "type": "string",
                      "description": "Command you want to execute"
                    }
                  },
                  "required": ["command"]
                }
                """);
    }

    @Override
    public boolean needsPermission() {
        return true;
    }

    @Override
    public String preview(JsonNode input) {
        String command = command(input);
        return command == null ? Tool.super.preview(input) : command;
    }

    @Override
    public ToolResult execute(JsonNode input) {
        String command = command(input);
        if (command == null) return error("Missing required parameter: command");

        Path outputFile = null;
        Process process = null;
        try {
            // 1. Describe the command, then start it
            outputFile = Files.createTempFile("nightcode", ".txt");

            ProcessBuilder builder = new ProcessBuilder("bash", "-lc", command)
                    .directory(new File(System.getProperty("user.dir")))  // run in the project folder
                    .redirectErrorStream(true)                            // put errors and output together
                    .redirectOutput(outputFile.toFile())                 // save them in a file
                    .redirectInput(new File("/dev/null"));     // nothing to type, so it can't wait for us
            builder.environment().remove("LLM_API_KEY");           // don't give the command your API key

            process = builder.start();

            // 2. Wait until it finishes, runs too long or prints too much
            String problem = waitForEnd(process, outputFile);
            if (problem != null) {
                stop(process);
                return error(problem + "\n" + readEnd(outputFile));
            }

            // 3. Exit code 0 means success, anything else is an error
            int exitCode = process.exitValue();
            return ToolResult.builder()
                    .content("Exit code: " + exitCode + "\n" + readEnd(outputFile))
                    .isError(exitCode != 0)
                    .build();

        } catch (IOException e) {
            return error("Failed to run the command: " + e.getMessage());
        } catch (InterruptedException e) {
            stop(process);
            Thread.currentThread().interrupt();
            return error("The command was interrupted");
        } finally {
            deleteQuietly(outputFile);
        }
    }

    // Returns null if the command finished by itself, or the reason why it must be stopped
    private static String waitForEnd(Process process, Path outputFile) throws IOException, InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(TIMEOUT_SECONDS);

        while (!process.waitFor(200, TimeUnit.MILLISECONDS)) {
            if (System.nanoTime() > deadline) return "Stopped: the command ran longer than " + TIMEOUT_SECONDS + " seconds";
            if (Files.size(outputFile) > MAX_FILE_BYTES) return "Stopped: the command printed too much output";
        }
        return null;
    }

    // A command can start other programs, so stop those first
    private static void stop(Process process) {
        process.descendants().forEach(ProcessHandle::destroyForcibly);
        process.destroyForcibly();
    }

    // Reads only the end of the file, because build errors are usually there
    private static String readEnd(Path outputFile) throws IOException {
        try (RandomAccessFile file = new RandomAccessFile(outputFile.toFile(), "r")) {
            long size = file.length();
            if (size == 0) return "(no output)";

            byte[] bytes = new byte[(int) Math.min(size, MAX_OUTPUT_BYTES)];
            file.seek(size - bytes.length);
            file.readFully(bytes);

            String text = new String(bytes, StandardCharsets.UTF_8);
            return size > MAX_OUTPUT_BYTES ? "[Only the end of the output is shown]\n" + text : text;
        }
    }

    private static void deleteQuietly(Path file) {
        if (file == null) return;
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            // It's only a temp file, so this is not worth an error
        }
    }

    // Returns null if the command is missing or blank
    private static String command(JsonNode input) {
        JsonNode node = input == null ? null : input.get("command");
        if (node == null || !node.isString() || node.asString().isBlank()) return null;
        return node.asString().trim();
    }

    private static ToolResult error(String message) {
        return ToolResult.builder().content(message).isError(true).build();
    }
}
