package com.intellisupport.ai.orchestrator.Service;

import com.intellisupport.ai.orchestrator.DTO.ChatResponse;
import com.intellisupport.ai.orchestrator.Enums.IntentType;
import com.intellisupport.ai.orchestrator.Prompt.SystemPrompts;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Set;

@Service
public class IntentClassifier {

    private final ChatClient chatClient;

    private static final Set<String> MEMORY_QUESTIONS = Set.of(
            "what is my name?",
            "what's my name?",
            "do you remember my name?",
            "what did i tell you earlier?",
            "what did i tell you before?",
            "what did i say earlier?",
            "what was my previous question?",
            "what did we discuss?",
            "what were we discussing?",
            "what do you remember about me?"
    );

    public IntentClassifier(
            @Qualifier("classifierChatClient")
            ChatClient chatClient) {

        this.chatClient = chatClient;
    }

    public ChatResponse classify(String message) {

        // Step 1: Normalize incoming message
        String normalizedMessage = message.trim()
                .toLowerCase(Locale.ROOT);

        // Step 2: Handle conversational memory questions
        // without calling the LLM classifier.
        if (MEMORY_QUESTIONS.contains(normalizedMessage)) {

            ChatResponse response = new ChatResponse();

            response.setIntent(IntentType.GENERAL_CHAT);
            response.setConfidence(0.99);
            response.setRequiresTool(false);

            return response;
        }

        // Step 3: Existing LLM-based intent classification
        BeanOutputConverter<ChatResponse> converter =
                new BeanOutputConverter<>(ChatResponse.class);

        return chatClient.prompt()

                .options(OllamaChatOptions.builder()
                        .temperature(0.0)
                        .build())

                .system(SystemPrompts.INTENT_CLASSIFIER + converter.getFormat())

                .user(message)

                .call()

                .entity(converter);
    }
}