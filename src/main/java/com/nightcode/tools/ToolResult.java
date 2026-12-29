package com.nightcode.tools;

import lombok.Builder;

@Builder
public record ToolResult(
        String content,
        Boolean isError
) {
}
