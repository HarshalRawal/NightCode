package com.nightcode.llm.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

@Builder
public record LLMUsage(
        @JsonProperty("input_tokens")
        int inputTokens,

        @JsonProperty("output_tokens")
        int outputTokens
) {
}
