package com.nightcode.tools;

import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

@Component
public class ReadFile implements Tool {

    private static final long MAX_BYTES = 100_000;

    private final ObjectMapper objectMapper;

    private final Path projectRoot = Path.of(System.getProperty("user.dir"));

    public ReadFile(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public String name() {
        return "read_file";
    }

    @Override
    public String description() {
        return "Reads the text content of a file and returns it. The path is relative to the project root; files outside it cannot be read.";
    }

    @Override
    public JsonNode inputSchema() {
        return objectMapper.readTree("""
                {
                  "type": "object",
                  "properties": {
                    "path": {
                      "type": "string",
                      "description":"the file path to from which you want to read the content"
                    }
                  },
                  "required": ["path"]
                }
                """);
    }

    @Override
    public ToolResult execute(JsonNode input) {
        JsonNode pathNode = input == null ? null : input.get("path");
        if (pathNode == null || !pathNode.isString() || pathNode.asString().isBlank()) {
            return error("Missing required parameter: path");
        }
        Path path;
        try {
            path = projectRoot.resolve(pathNode.asString());
        } catch (InvalidPathException e) {
            return error("Invalid path: " + pathNode.asString());
        }
        try {
            if (!Files.exists(path)) return error("File not found: " + pathNode.asString());
            Path realPath = path.toRealPath();
            if (!realPath.startsWith(projectRoot.toRealPath())) {
                return error("Access outside project directory is not allowed");
            }
            path = realPath;
            if (!Files.isRegularFile(path)) return error("Not a regular file: " + pathNode.asString());

            long size = Files.size(path);
            if (size > MAX_BYTES) {
                return error("File too large (" + size + " bytes, limit " + MAX_BYTES + "): " + path);
            }
            return ToolResult.builder()
                    .content(Files.readString(path, StandardCharsets.UTF_8))
                    .isError(false)
                    .build();
        } catch (IOException e) {
            return error("Failed to read " + path + ": " + e.getMessage());
        }
    }

    private static ToolResult error(String message) {
        return ToolResult.builder().content(message).isError(true).build();
    }
}
