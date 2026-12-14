package com.intellisupport.ai.orchestrator.Service;

import com.intellisupport.ai.orchestrator.DTO.ChatResponse;
import com.intellisupport.ai.orchestrator.Enums.IntentType;
import org.springframework.stereotype.Service;

@Service
public class IntentRouter {

    public String route(ChatResponse response) {

        if (response == null || response.getIntent() == null) {
            return "FALLBACK";
        }

        IntentType intent = response.getIntent();

        switch (intent) {

            case GENERAL_CHAT:
                return "LLM";

            case PAYMENT_STATUS:
            case PAYMENT_HISTORY:
            case FAILED_PAYMENT:
                return "PAYMENT_SERVICE";

            case ORDER_STATUS:
            case ORDER_HISTORY:
                return "ORDER_SERVICE";

            case REFUND_STATUS:
            case REFUND_REQUEST:
                return "REFUND_SERVICE";

            case REFUND_POLICY:
                return "RAG_ENGINE";

            case INVOICE_REQUEST:
                return "NOTIFICATION_SERVICE";

            case BILLING_QUERY:
                return "PAYMENT_SERVICE";

            case ACCOUNT_ISSUE:
                return "USER_SERVICE";

            case HUMAN_SUPPORT:
                return "TICKET_SERVICE";

            case OUT_OF_SCOPE:
            case UNKNOWN:
            default:
                return "FALLBACK";
        }
    }
}