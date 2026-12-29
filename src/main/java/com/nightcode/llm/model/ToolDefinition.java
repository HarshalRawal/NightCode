package com.nightcode.llm.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import tools.jackson.databind.JsonNode;

@Builder
public record ToolDefinition(
        String name,
        String description,
        @JsonProperty("input_schema")
        JsonNode inputSchema
) {
}
