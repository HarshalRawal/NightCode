package com.nightcode.llm.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

import java.util.List;
import java.util.Map;

@Builder
public  record LLMResponse(
        String id,
        String model,
        Role role,
        List<ContentBlock> content,
        @JsonProperty("stop_reason")
        String stopReason,
        LLMUsage usage
) {
}
