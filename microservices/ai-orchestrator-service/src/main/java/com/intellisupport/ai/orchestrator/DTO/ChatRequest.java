package com.intellisupport.ai.orchestrator.DTO;

import jakarta.validation.constraints.NotBlank;

public record ChatRequest(

        @NotBlank(message = "Conversation ID is required")
        String conversationId,

        @NotBlank(message = "Message cannot be empty")
        String message

) {
}