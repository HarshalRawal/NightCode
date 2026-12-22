package com.nightcode.llm.model;


import lombok.Builder;

@Builder
public record ContentBlock(
        String type,
        String text
) {
}
