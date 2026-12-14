package com.intellisupport.ai.orchestrator.Tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

@Component
public class RefundTools {

    @Tool(description = "Check the current refund status using refund ID")
    public String getRefundStatus(String refundId) {

        return """
                {
                    "refundId": "%s",
                    "status": "PROCESSING",
                    "estimatedDays": 5
                }
                """.formatted(refundId);
    }
}