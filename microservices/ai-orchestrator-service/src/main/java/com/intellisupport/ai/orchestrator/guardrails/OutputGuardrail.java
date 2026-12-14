package com.intellisupport.ai.orchestrator.guardrails;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

@Slf4j
@Component
public class OutputGuardrail {

    private static final String SAFE_FALLBACK =
            "I'm sorry, I couldn't generate a response. "
                    + "Please contact customer support for assistance.";

    private static final List<Pattern> SENSITIVE_PATTERNS = List.of(

            // Stripe secret keys
            Pattern.compile("\\bsk_(live|test)_[A-Za-z0-9]+\\b"),

            // Stripe webhook secrets
            Pattern.compile("\\bwhsec_[A-Za-z0-9]+\\b"),

            // AWS access key IDs
            Pattern.compile("\\bAKIA[0-9A-Z]{16}\\b"),

            // GitHub personal access tokens
            Pattern.compile("\\bgh[pousr]_[A-Za-z0-9]{20,}\\b"),

            // Private key headers
            Pattern.compile("-----BEGIN ([A-Z ]+)?PRIVATE KEY-----"),

            // Credentials exposed as key-value pairs
            Pattern.compile(
                    "(?i)\\b(password|client_secret|api_key|"
                            + "access_token|refresh_token)\\s*[:=]\\s*\\S+"
            ),

            // Bearer tokens
            Pattern.compile(
                    "(?i)\\bBearer\\s+[A-Za-z0-9._~+/=-]{20,}"
            )
    );

    public String validate(String response) {

        if (response == null || response.isBlank()) {
            log.warn("Output validation failed: Empty response");
            return SAFE_FALLBACK;
        }

        String cleanedResponse = response.trim();

        for (Pattern pattern : SENSITIVE_PATTERNS) {

            if (pattern.matcher(cleanedResponse).find()) {

                log.warn(
                        "Output security violation detected: "
                                + "Potential credential leakage"
                );

                return SAFE_FALLBACK;
            }
        }

        log.info("Output security validation passed");

        return cleanedResponse;
    }
}