
package com.intellisupport.ai.orchestrator.rag.service;

import java.util.List;
import java.util.stream.Collectors;

import com.intellisupport.ai.orchestrator.Prompt.SystemPrompts;
import com.intellisupport.ai.orchestrator.advisor.PromptIsolationAdvisor;
import com.intellisupport.ai.orchestrator.guardrails.RagPolicyGuardrail;
import com.intellisupport.ai.orchestrator.rag.retrieval.RagRetrievalService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class RagAnswerService {

    private static final String SAFE_FALLBACK =
            "I couldn't verify the answer against our knowledge base. "
                    + "Please contact customer support for assistance.";

    private final ChatClient chatClient;
    private final RagRetrievalService retrievalService;
    private final RagPolicyGuardrail ragPolicyGuardrail;

    public RagAnswerService(
            ChatClient.Builder chatClientBuilder,
            RagRetrievalService retrievalService,
            PromptIsolationAdvisor promptIsolationAdvisor,
            RagPolicyGuardrail ragPolicyGuardrail) {

        this.chatClient = chatClientBuilder
                .defaultAdvisors(
                        promptIsolationAdvisor,
                        new SimpleLoggerAdvisor()
                )
                .build();

        this.retrievalService = retrievalService;
        this.ragPolicyGuardrail = ragPolicyGuardrail;
    }

    public String generateAnswer(String question) {

        try {

            List<Document> documents =
                    retrievalService.searchKnowledgeBase(question);

            if (documents.isEmpty()) {
                log.info("No relevant knowledge base documents found");
                return SAFE_FALLBACK;
            }

            String context = buildContext(documents);

            String answer = generateResponse(context, question);

            if (answer == null || answer.isBlank()) {
                log.warn("RAG generated an empty response");
                return SAFE_FALLBACK;
            }

            if (!ragPolicyGuardrail.validate(context, question, answer)) {
                log.warn("RAG policy validation rejected generated answer");
                return SAFE_FALLBACK;
            }

            log.info("RAG answer successfully generated and validated");

            return answer.trim();

        } catch (Exception exception) {

            log.error("RAG answer generation failed", exception);

            return SAFE_FALLBACK;
        }
    }

    private String buildContext(List<Document> documents) {

        return documents.stream()
                .map(document -> {

                    String source = String.valueOf(
                            document.getMetadata().get("source")
                    );

                    String title = String.valueOf(
                            document.getMetadata().get("title")
                    );

                    return """
                            Source: %s
                            Section: %s
                            Content: %s
                            """.formatted(
                            source,
                            title,
                            document.getText()
                    );
                })
                .collect(Collectors.joining("\n"));
    }

    private String generateResponse(String context, String question) {

        return chatClient.prompt()

                .system(SystemPrompts.RAG_SUPPORT)

                .user("""
                        <knowledge_base_context>
                        %s
                        </knowledge_base_context>

                        <customer_question>
                        %s
                        </customer_question>

                        Provide an answer based strictly on the context.
                        """.formatted(context, question))

                .call()
                .content();
    }
}
