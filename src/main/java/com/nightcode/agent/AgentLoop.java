package com.nightcode.agent;

import com.nightcode.config.NightCodeProperties;
import com.nightcode.llm.LLMClient;
import com.nightcode.llm.model.ContentBlock;
import com.nightcode.llm.model.LLMRequest;
import com.nightcode.llm.model.LLMResponse;
import com.nightcode.tools.ToolRegistry;
import com.nightcode.tools.ToolResult;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Component
@AllArgsConstructor
public class AgentLoop {

    private final ToolRegistry toolRegistry;
    private final LLMClient llmClient;
    private final NightCodeProperties nightCodeProperties;
    private final Conversation conversation;

    private static final int MAX_ROUNDS = 25;

    public String run(String userText) {

        int start = conversation.size();

        try {

            conversation.addUser(
                    List.of(
                            ContentBlock.builder()
                                    .type("text")
                                    .text(userText)
                                    .build()
                    )
            );

            for (int round = 0; round < MAX_ROUNDS; round++) {

                LLMRequest llmRequest = LLMRequest.builder()
                        .model(nightCodeProperties.model())
                        .maxTokens(nightCodeProperties.maxTokens())
                        .messages(conversation.messages())
                        .tools(toolRegistry.definitions())
                        .system(SystemPrompt.TEXT)
                        .build();

                //logJson("REQUEST (round " + (round + 1) + ")", llmRequest); // TEMP LOG
                LLMResponse llmResponse = llmClient.send(llmRequest);
                //logJson("RESPONSE (round " + (round + 1) + ")", llmResponse); // TEMP LOG

                if ("tool_use".equals(llmResponse.stopReason())) {


                    conversation.addAssistant(llmResponse.content());

                    List<ContentBlock> toolResults = new ArrayList<>();

                    for (ContentBlock block : llmResponse.content()) {
                        if (!"tool_use".equals(block.type())) continue;
                        ToolResult result = toolRegistry.execute(block.name(), block.input());
                        toolResults.add(ContentBlock.builder()
                                .type("tool_result")
                                .toolUseId(block.id())
                                .content(result.content())
                                .isError(result.isError())
                                .build());
                    }
                    conversation.addUser(toolResults);
                    continue;
                }

                String text = llmResponse.content().stream()
                        .filter(block -> "text".equals(block.type()))
                        .map(ContentBlock::text)
                        .collect(Collectors.joining("\n"));


                if ("end_turn".equals(llmResponse.stopReason()) && !text.isBlank()) {
                    conversation.addAssistant(llmResponse.content());
                    return text;
                }


                conversation.rollbackTo(start);
                return text + "\n[Stopped: " + llmResponse.stopReason() + "]";
            }

            throw new IllegalStateException("Agent exceeded " + MAX_ROUNDS + " rounds without finishing");

        } catch (RuntimeException ex) {


            conversation.rollbackTo(start);

            throw ex;
        }
    }


    private static final JsonMapper LOG_MAPPER = JsonMapper.builder()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .build();

    private static void logJson(String title, Object value) {
        System.out.println("\n===== " + title + " =====");
        System.out.println(LOG_MAPPER.writeValueAsString(value));
    }
}
