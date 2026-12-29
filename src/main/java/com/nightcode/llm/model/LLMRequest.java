package com.nightcode.llm.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

import java.util.List;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record LLMRequest(
        String model,
        @JsonProperty("max_tokens")
        int maxTokens,
        List<Message> messages,
        List<ToolDefinition> tools,
        String system
) {
}
