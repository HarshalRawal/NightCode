package com.nightcode.tools;
import tools.jackson.databind.JsonNode;

public interface Tool {
    String name();
    String description();
    JsonNode inputSchema();
    ToolResult execute(JsonNode input);
    default boolean needsPermission(){
        return false;
    }

    // What the user sees before they allow the tool to run
    default String preview(JsonNode input){
        return String.valueOf(input);
    }
}
