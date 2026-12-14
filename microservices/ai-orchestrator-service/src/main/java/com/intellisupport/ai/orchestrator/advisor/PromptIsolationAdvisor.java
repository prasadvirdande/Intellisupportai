package com.intellisupport.ai.orchestrator.advisor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class PromptIsolationAdvisor implements CallAdvisor {

    private static final String CONTEXT_START =
            "<knowledge_base_context>";

    private static final String CONTEXT_END =
            "</knowledge_base_context>";

    private static final String QUESTION_START =
            "<customer_question>";

    private static final String QUESTION_END =
            "</customer_question>";

    @Override
    public ChatClientResponse adviseCall(
            ChatClientRequest request,
            CallAdvisorChain chain) {

        log.info("PromptIsolationAdvisor: Before LLM execution");

        String userMessage = request.prompt()
                .getUserMessage()
                .getText();

        validatePromptBoundaries(userMessage);

        ChatClientResponse response = chain.nextCall(request);

        log.info("PromptIsolationAdvisor: After LLM execution");

        return response;
    }

    private void validatePromptBoundaries(String userMessage) {

        if (userMessage == null || userMessage.isBlank()) {
            throw new IllegalArgumentException(
                    "Customer prompt cannot be empty"
            );
        }

        int contextStart = userMessage.indexOf(CONTEXT_START);
        int contextEnd = userMessage.indexOf(CONTEXT_END);

        int questionStart = userMessage.indexOf(QUESTION_START);
        int questionEnd = userMessage.indexOf(QUESTION_END);

        if (contextStart == -1 || contextEnd == -1
                || questionStart == -1 || questionEnd == -1) {

            throw new IllegalArgumentException(
                    "Invalid prompt structure: Missing required boundaries"
            );
        }

        if (contextStart >= contextEnd
                || questionStart >= questionEnd
                || contextEnd >= questionStart) {

            throw new IllegalArgumentException(
                    "Invalid prompt structure: Incorrect boundary ordering"
            );
        }

        log.info("PromptIsolationAdvisor: Prompt structure validated");
    }

    @Override
    public String getName() {
        return "PromptIsolationAdvisor";
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}