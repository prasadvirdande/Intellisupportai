package com.intellisupport.ai.orchestrator.DTO;

import com.intellisupport.ai.orchestrator.Enums.IntentType;

public class ChatResponse {

    private String response;
    private IntentType intent;
    private double confidence;
    private boolean requiresTool;

    public ChatResponse() {
    }

    public String getResponse() {
        return response;
    }

    public void setResponse(String response) {
        this.response = response;
    }

    public IntentType getIntent() {
        return intent;
    }

    public void setIntent(IntentType intent) {
        this.intent = intent;
    }

    public double getConfidence() {
        return confidence;
    }

    public void setConfidence(double confidence) {
        this.confidence = confidence;
    }

    public boolean isRequiresTool() {
        return requiresTool;
    }

    public void setRequiresTool(boolean requiresTool) {
        this.requiresTool = requiresTool;
    }
}