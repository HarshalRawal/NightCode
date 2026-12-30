package com.nightcode.tools;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Component
@AllArgsConstructor
public class Search implements Tool {

    private static final int MAX_MATCHES = 100;
    private static final int MAX_LINE_LENGTH = 200;
    private static final long MAX_FILE_BYTES = 1_000_000;

    // Folders that are large or useless to the model
    private static final Set<String> SKIP = Set.of(".git", ".idea", "target", "node_modules");

    private final ObjectMapper objectMapper;

    private final Path projectRoot = Path.of(System.getProperty("user.dir"));

    @Override
    public String name() {
        return "search";
    }

    @Override
    public String description() {
        return "Search for text inside the project's files. Returns each matching line as path:line number: text. "
                + "The search is plain text (not regex) and ignores upper and lower case. "
                + "Use this to find where something is defined or used.";
    }

    @Override
    public JsonNode inputSchema() {
        return objectMapper.readTree("""
                {
                  "type": "object",
                  "properties": {
                    "query": {
                      "type": "string",
                      "description": "The text to look for"
                    },
                    "path": {
                      "type": "string",
                      "description": "Optional file or folder to search in, relative to the project root. Defaults to '.' (the whole project) when omitted."
                    }
                  },
                  "required": ["query"]
                }
                """);
    }

    @Override
    public ToolResult execute(JsonNode input) {
        String query = textOr(input, "query", "");
        if (query.isEmpty()) return error("Missing required parameter: query");

        String requested = textOr(input, "path", ".");
        try {
            // 1. Turn the text into a real path and check it is allowed
            Path root = projectRoot.toRealPath();
            Path start = root.resolve(requested);

            if (!Files.exists(start)) return error("Path not found: " + requested);

            start = start.toRealPath();
            if (!start.startsWith(root)) return error("Access outside project directory is not allowed");

            // 2. Collect the matching lines, then build the text the model will read
            List<String> matches = findMatches(root, start, query);
            if (matches.isEmpty()) return success("No matches found for: " + query);

            boolean cutOff = matches.size() > MAX_MATCHES;
            if (cutOff) matches.removeLast();

            String output = String.join("\n", matches);
            if (cutOff) {
                output += "\n[Stopped at " + MAX_MATCHES + " matches. Use a more specific query or path.]";
            }
            return success(output);

        } catch (InvalidPathException e) {
            return error("Invalid path: " + requested);
        } catch (IOException e) {
            return error("Failed to search " + requested + ": " + e.getMessage());
        }
    }

    // Walks through the files and checks each one. Stops at MAX_MATCHES + 1,
    // so the caller can tell that there were more matches than the limit.
    private static List<String> findMatches(Path root, Path start, String query) throws IOException {
        List<String> matches = new ArrayList<>();

        Files.walkFileTree(start, new SimpleFileVisitor<Path>() {

            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                if (SKIP.contains(dir.getFileName().toString())) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (attrs.isRegularFile() && attrs.size() <= MAX_FILE_BYTES) {
                    searchFile(root, file, query.toLowerCase(), matches);
                }
                return matches.size() > MAX_MATCHES ? FileVisitResult.TERMINATE : FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException e) {
                return FileVisitResult.CONTINUE;
            }
        });

        return matches;
    }

    // Adds every line of one file that contains the query
    private static void searchFile(Path root, Path file, String lowerCaseQuery, List<String> matches) {
        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return; // not a text file (an image, for example) or not readable: skip it
        }

        for (int i = 0; i < lines.size() && matches.size() <= MAX_MATCHES; i++) {
            String line = lines.get(i);
            if (line.toLowerCase().contains(lowerCaseQuery)) {
                matches.add(root.relativize(file) + ":" + (i + 1) + ": " + shorten(line.strip()));
            }
        }
    }

    // One very long line (minified code, for example) would waste tokens
    private static String shorten(String line) {
        return line.length() <= MAX_LINE_LENGTH ? line : line.substring(0, MAX_LINE_LENGTH) + "...";
    }

    private static String textOr(JsonNode input, String field, String defaultValue) {
        JsonNode node = input == null ? null : input.get(field);
        if (node == null || !node.isString() || node.asString().isBlank()) {
            return defaultValue;
        }
        return node.asString();
    }

    private static ToolResult success(String content) {
        return ToolResult.builder().content(content).isError(false).build();
    }

    private static ToolResult error(String message) {
        return ToolResult.builder().content(message).isError(true).build();
    }
}
