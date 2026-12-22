package com.nightcode.llm.model;
import lombok.Builder;

import java.util.List;

@Builder
public record Message (
       Role role,
       List<ContentBlock> content
)
{}
