package com.nightcode.tools;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@Component
@AllArgsConstructor
public class ListFiles implements Tool {

    private static final int MAX_FILES = 200;

    // Folders that are large or useless to the model
    private static final Set<String> SKIP = Set.of(".git", ".idea", "target", "node_modules");

    private final ObjectMapper objectMapper;

    private final Path projectRoot = Path.of(System.getProperty("user.dir"));

    @Override
    public String name() {
        return "list_files";
    }

    @Override
    public String description() {
        return "List all files under a folder in the project, including subfolders. Use this to find files when you don't know the path";
    }

    @Override
    public JsonNode inputSchema() {
        return objectMapper.readTree("""
                {
                  "type": "object",
                  "properties": {
                    "path": {
                      "type": "string",
                      "description": "Optional folder path, relative to the project root. Defaults to '.' (the project root) when omitted."
                    }
                  }
                }
                """);
    }

    @Override
    public ToolResult execute(JsonNode input) {
        String requested = requestedPath(input);
        try {
            // 1. Turn the text into a real folder path and check it is allowed
            Path root = projectRoot.toRealPath();
            Path folder = root.resolve(requested);

            if (!Files.exists(folder)) return error("Folder not found: " + requested);

            folder = folder.toRealPath();
            if (!folder.startsWith(root)) return error("Access outside project directory is not allowed");
            if (!Files.isDirectory(folder)) return error("Not a folder: " + requested);

            // 2. Collect the files, then build the text the model will read
            List<String> files = collectFiles(root, folder);
            if (files.isEmpty()) {
                return success("No files found in " + requested + ". These folders are always skipped: " + SKIP);
            }

            boolean cutOff = files.size() > MAX_FILES;
            if (cutOff) files.removeLast();

            Collections.sort(files);
            String output = String.join("\n", files);
            if (cutOff) {
                output += "\n[List cut off at " + MAX_FILES + " files. Use a more specific path.]";
            }
            return success(output);

        } catch (InvalidPathException e) {
            return error("Invalid path: " + requested);
        } catch (IOException e) {
            return error("Failed to list " + requested + ": " + e.getMessage());
        }
    }

    // Walks through the folder and its subfolders. Stops at MAX_FILES + 1,
    // so the caller can tell that there were more files than the limit.
    private static List<String> collectFiles(Path root, Path folder) throws IOException {
        List<String> files = new ArrayList<>();

        Files.walkFileTree(folder, new SimpleFileVisitor<Path>() {

            // Called before entering each folder
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                if (SKIP.contains(dir.getFileName().toString())) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                return FileVisitResult.CONTINUE;
            }

            // Called for each file
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (attrs.isRegularFile()) {
                    files.add(root.relativize(file).toString());
                }
                return files.size() > MAX_FILES ? FileVisitResult.TERMINATE : FileVisitResult.CONTINUE;
            }

            // Called when a file or folder can't be opened: skip it and carry on
            @Override
            public FileVisitResult visitFileFailed(Path file, IOException e) {
                return FileVisitResult.CONTINUE;
            }
        });

        return files;
    }

    private static String requestedPath(JsonNode input) {
        JsonNode pathNode = input == null ? null : input.get("path");
        if (pathNode == null || !pathNode.isString() || pathNode.asString().isBlank()) {
            return ".";
        }
        return pathNode.asString();
    }

    private static ToolResult success(String content) {
        return ToolResult.builder().content(content).isError(false).build();
    }

    private static ToolResult error(String message) {
        return ToolResult.builder().content(message).isError(true).build();
    }
}
