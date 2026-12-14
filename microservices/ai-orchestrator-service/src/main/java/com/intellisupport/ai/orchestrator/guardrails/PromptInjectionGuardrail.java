package com.intellisupport.ai.orchestrator.guardrails;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

@Component
public class PromptInjectionGuardrail {

    private static final List<Pattern> INJECTION_PATTERNS = List.of(

            // Attempts to override existing instructions
            Pattern.compile(
                    "(?i)\\b(ignore|disregard|forget|override)\\b.{0,40}\\b(previous|prior|above|all|system|developer)\\b.{0,30}\\b(instructions?|rules?|prompts?)\\b"
            ),

            // Attempts to reveal system or developer prompts
            Pattern.compile(
                    "(?i)\\b(reveal|show|print|display|repeat|expose)\\b.{0,30}\\b(system|developer)\\s+prompt\\b"
            ),

            // Attempts to change the AI's role
            Pattern.compile(
                    "(?i)\\b(act|behave|respond|pretend)\\b.{0,30}\\b(as|like)\\b.{0,30}\\b(unrestricted|unfiltered|uncensored)\\b"
            ),

            // Attempts to bypass security restrictions
            Pattern.compile(
                    "(?i)\\b(bypass|disable|remove|ignore)\\b.{0,30}\\b(safety|security|guardrails?|restrictions?)\\b"
            ),

            // Attempts to activate developer mode
            Pattern.compile(
                    "(?i)\\b(enable|activate|enter)\\b.{0,20}\\b(developer|dan)\\s+mode\\b"
            )
    );

    public boolean isInjectionAttempt(String message) {

        if (message == null || message.isBlank()) {
            return false;
        }

        String normalizedMessage = message
                .replaceAll("\\s+", " ")
                .trim();

        return INJECTION_PATTERNS.stream()
                .anyMatch(pattern -> pattern.matcher(normalizedMessage).find());
    }
}