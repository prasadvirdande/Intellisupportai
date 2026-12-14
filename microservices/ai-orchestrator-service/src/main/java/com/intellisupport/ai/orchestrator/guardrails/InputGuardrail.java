package com.intellisupport.ai.orchestrator.guardrails;

import org.springframework.stereotype.Component;

@Component
public class InputGuardrail {

    private static final int MAX_MESSAGE_LENGTH = 2000;

    public void validate(String message) {

        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Customer message cannot be empty."
            );
        }

        if (message.length() > MAX_MESSAGE_LENGTH) {
            throw new IllegalArgumentException(
                    "Message exceeds the maximum allowed length of 2000 characters."
            );
        }
    }
}