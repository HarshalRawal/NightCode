package com.nightcode.llm.model;


import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import tools.jackson.databind.JsonNode;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ContentBlock(
        String type,
        String text,
        String thinking,
        String signature,
        String id,
        JsonNode input,
        String name,
        @JsonProperty("tool_use_id")
        String toolUseId,
        String content,
        @JsonProperty("is_error")
        Boolean isError
) {
}
