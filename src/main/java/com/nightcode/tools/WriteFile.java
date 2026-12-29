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
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.stream.Collectors;

@Component
@AllArgsConstructor
public class WriteFile implements Tool {

    private static final int MAX_PREVIEW_LINES = 40;

    private final ObjectMapper objectMapper;

    private final Path projectRoot = Path.of(System.getProperty("user.dir"));

    @Override
    public String name() {
        return "write_file";
    }

    @Override
    public String description() {
        return "Create a new text file with the given content. Missing folders are created too. "
                + "Fails if the file already exists; use edit_file to change an existing file.";
    }

    @Override
    public JsonNode inputSchema() {
        return objectMapper.readTree("""
                {
                  "type": "object",
                  "properties": {
                    "path": {
                      "type": "string",
                      "description": "Path of the new file, relative to the project root"
                    },
                    "content": {
                      "type": "string",
                      "description": "The full text to put in the file"
                    }
                  },
                  "required": ["path", "content"]
                }
                """);
    }

    @Override
    public boolean needsPermission() {
        return true;
    }

    // Shows the first lines of the new file with "+ "
    @Override
    public String preview(JsonNode input) {
        String path = text(input, "path");
        String content = text(input, "content");
        if (path == null || content == null) return Tool.super.preview(input);
        if (content.isEmpty()) return path + "\n(empty file)";

        List<String> lines = content.lines().toList();
        String shown = lines.stream()
                .limit(MAX_PREVIEW_LINES)
                .map(line -> "+ " + line)
                .collect(Collectors.joining("\n"));

        int hidden = lines.size() - MAX_PREVIEW_LINES;
        if (hidden > 0) shown += "\n... " + hidden + " more lines";
        return path + "\n" + shown;
    }

    @Override
    public ToolResult execute(JsonNode input) {
        String requested = text(input, "path");
        String content = text(input, "content");
        if (requested == null || requested.isBlank()) return error("Missing required parameter: path");
        if (content == null) return error("Missing required parameter: content");

        try {
            // 1. Work out where the file should go and check it is allowed
            Path root = projectRoot.toRealPath();
            Path file = root.resolve(requested).normalize();

            if (!isInsideProject(root, file)) return error("Access outside project directory is not allowed");
            if (Files.isDirectory(file)) return error("This is a folder, not a file: " + requested);
            if (Files.exists(file)) return error("File already exists: " + requested + ". Use edit_file to change it.");

            // 2. Create the missing folders, then the file.
            // CREATE_NEW means: fail if the file exists, never overwrite it.
            Files.createDirectories(file.getParent());
            Files.writeString(file, content, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);

            return ToolResult.builder().content("Created " + root.relativize(file)).isError(false).build();

        } catch (InvalidPathException e) {
            return error("Invalid path: " + requested);
        } catch (IOException e) {
            return error("Failed to write " + requested + ": " + e);
        }
    }

    // toRealPath() only works on paths that exist, and the new file doesn't exist yet.
    // So go up to the nearest folder that does exist, and check that one.
    private static boolean isInsideProject(Path root, Path file) throws IOException {
        if (!file.startsWith(root)) return false;

        Path existing = file;
        while (!Files.exists(existing)) {
            existing = existing.getParent();
        }
        return existing.toRealPath().startsWith(root);
    }

    private static String text(JsonNode input, String field) {
        JsonNode node = input == null ? null : input.get(field);
        return node == null || !node.isString() ? null : node.asString();
    }

    private static ToolResult error(String message) {
        return ToolResult.builder().content(message).isError(true).build();
    }
}
