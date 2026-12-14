package com.intellisupport.ai.orchestrator.guardrails;

import com.intellisupport.ai.orchestrator.Prompt.SystemPrompts;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class RagPolicyGuardrail {

    private final ChatClient chatClient;

    public RagPolicyGuardrail(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    public boolean validate(String context, String question, String answer) {

        log.info("Starting RAG policy validation");

        String result = chatClient.prompt()
                .system(SystemPrompts.RAG_SUPPORT)
                .user("""
                        <knowledge_base_context>
                        %s
                        </knowledge_base_context>

                        <customer_question>
                        %s
                        </customer_question>

                        <generated_answer>
                        %s
                        </generated_answer>

                        Evaluate whether the generated answer is supported
                        by the knowledge base.
                        """.formatted(context, question, answer))
                .call()
                .content();

        log.info("RAG policy validator raw response: [{}]", result);

        boolean valid = result != null
                && result.trim().matches("(?is)^VALID\\b.*");

        log.info("RAG policy validation result: {}", valid);

        return valid;
    }
}