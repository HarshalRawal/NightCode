package com.nightcode.tools;
import tools.jackson.databind.JsonNode;

public interface Tool {
    String name();
    String description();
    JsonNode inputSchema();
    ToolResult execute(JsonNode input);
}
