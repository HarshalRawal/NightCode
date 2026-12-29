package com.nightcode.tools;

import lombok.Builder;
import org.springframework.boot.jackson.autoconfigure.JacksonProperties;
import tools.jackson.databind.JsonNode;

@Builder
public record ToolCall(String id, JsonNode input) {
}
