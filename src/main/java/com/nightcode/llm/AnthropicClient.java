package com.nightcode.llm;

import com.nightcode.config.NightCodeProperties;
import com.nightcode.llm.model.LLMRequest;
import com.nightcode.llm.model.LLMResponse;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;


@Component
@Primary
public class AnthropicClient implements LLMClient{

    private final RestClient restClient;

    public AnthropicClient(RestClient.Builder builder, NightCodeProperties properties){
           this.restClient = builder
                   .baseUrl("https://api.anthropic.com")
                   .defaultHeader("x-api-key", properties.apiKey())
                   .defaultHeader("anthropic-version","2026-10-21")
                   .build();
    }

    @Override
    public LLMResponse send(LLMRequest request) {
        return  restClient.post()
                .uri("/v1/messages")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(LLMResponse.class);
    }
}
