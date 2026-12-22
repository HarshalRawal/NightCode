package com.nightcode.agent;


import com.nightcode.config.NightCodeProperties;
import com.nightcode.llm.LLMClient;
import com.nightcode.llm.model.*;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Component
@AllArgsConstructor
public class Conversation {

    private final List<Message> messages = new ArrayList<>();
    private final LLMClient llmClient;
    private final NightCodeProperties properties;

    public String ask(String userText){
        Message userMessage  = new Message(Role.USER,
                List.of( new ContentBlock("text",userText)));
        messages.addLast(userMessage);
        try {
            LLMRequest request  = LLMRequest.builder()
                    .messages(messages)
                    .model(properties.model())
                    .maxTokens(properties.maxTokens())
                    .build();

            LLMResponse response = llmClient.send(request);
            String assistantText = response.content().stream()
                    .filter(block->"text".equals(block.type()))
                    .map(ContentBlock::text)
                    .filter(Objects::nonNull)
                    .collect(Collectors.joining("\n"));
            if(assistantText.isBlank()){
                messages.removeLast();
                return "No text response received. Stop reason: "
                        + response.stopReason();
            }
            Message assistantMessage = Message.builder()
                    .role(Role.ASSISTANT)
                    .content(List.of(new ContentBlock("text",assistantText)))
                    .build();
            messages.addLast(assistantMessage);

            return  assistantText;
        } catch (RuntimeException e) {
            messages.removeLast();
            throw e;
        }

    }
}
