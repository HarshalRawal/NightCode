package com.nightcode.llm.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum Role {
    @JsonProperty("assistant")
    ASSISTANT ,
    @JsonProperty("user")
    USER
}
