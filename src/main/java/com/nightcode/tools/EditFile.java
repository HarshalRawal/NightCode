package com.nightcode.tools;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.stream.Collectors;

@Component
@AllArgsConstructor
public class EditFile implements Tool {

    private final ObjectMapper objectMapper;

    private final Path projectRoot = Path.of(System.getProperty("user.dir"));

    @Override
    public String name() {
        return "edit_file";
    }

    @Override
    public String description() {
        return "Change an existing text file by replacing one piece of text. "
                + "Read the file first. old_text must match the file exactly, including spaces and line breaks, "
                + "and must appear only once; include nearby lines if needed to make it unique.";
    }

    @Override
    public JsonNode inputSchema() {
        return objectMapper.readTree("""
                {
                  "type": "object",
                  "properties": {
                    "path": {
                      "type": "string",
                      "description": "Path of the file to change, relative to the project root"
                    },
                    "old_text": {
                      "type": "string",
                      "description": "The exact text to replace"
                    },
                    "new_text": {
                      "type": "string",
                      "description": "The text to put in its place. Use an empty string to delete old_text."
                    }
                  },
                  "required": ["path", "old_text", "new_text"]
                }
                """);
    }

    @Override
    public boolean needsPermission() {
        return true;
    }

    // Shows the removed lines with "- " and the new lines with "+ "
    @Override
    public String preview(JsonNode input) {
        String path = text(input, "path");
        String oldText = text(input, "old_text");
        String newText = text(input, "new_text");
        if (path == null || oldText == null || newText == null) return Tool.super.preview(input);

        return path + withPrefix("- ", oldText) + withPrefix("+ ", newText);
    }

    @Override
    public ToolResult execute(JsonNode input) {
        String requested = text(input, "path");
        String oldText = text(input, "old_text");
        String newText = text(input, "new_text");
        if (requested == null || requested.isBlank()) return error("Missing required parameter: path");
        if (oldText == null || oldText.isEmpty()) return error("Missing required parameter: old_text");
        if (newText == null) return error("Missing required parameter: new_text");
        if (oldText.equals(newText)) return error("old_text and new_text are the same");

        try {
            // 1. Find the file and check it is allowed
            Path root = projectRoot.toRealPath();
            Path file = root.resolve(requested);

            if (!Files.exists(file)) return error("File not found: " + requested + ". Use write_file to create it.");

            file = file.toRealPath();
            if (!file.startsWith(root)) return error("Access outside project directory is not allowed");
            if (!Files.isRegularFile(file)) return error("Not a regular file: " + requested);

            // 2. Find old_text and make sure it appears exactly once
            String content = Files.readString(file, StandardCharsets.UTF_8);

            int start = content.indexOf(oldText);
            if (start == -1) {
                return error("old_text was not found in " + requested + ". Read the file and copy the text exactly.");
            }
            if (content.indexOf(oldText, start + 1) != -1) {
                return error("old_text appears more than once in " + requested + ". Include more of the nearby lines.");
            }

            // 3. Text before the match + new text + text after the match
            String updated = content.substring(0, start) + newText + content.substring(start + oldText.length());
            Files.writeString(file, updated, StandardCharsets.UTF_8);

            return ToolResult.builder().content("Edited " + root.relativize(file)).isError(false).build();

        } catch (InvalidPathException e) {
            return error("Invalid path: " + requested);
        } catch (IOException e) {
            return error("Failed to edit " + requested + ": " + e);
        }
    }

    private static String withPrefix(String prefix, String text) {
        return text.lines().map(line -> "\n" + prefix + line).collect(Collectors.joining());
    }

    private static String text(JsonNode input, String field) {
        JsonNode node = input == null ? null : input.get(field);
        return node == null || !node.isString() ? null : node.asString();
    }

    private static ToolResult error(String message) {
        return ToolResult.builder().content(message).isError(true).build();
    }
}
