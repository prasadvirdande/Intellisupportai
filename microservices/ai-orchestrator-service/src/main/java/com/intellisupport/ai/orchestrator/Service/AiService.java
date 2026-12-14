package com.intellisupport.ai.orchestrator.Service;

import com.intellisupport.ai.orchestrator.DTO.ChatResponse;
import com.intellisupport.ai.orchestrator.Prompt.SystemPrompts;
import com.intellisupport.ai.orchestrator.Tools.OrderTools;
import com.intellisupport.ai.orchestrator.Tools.PaymentTools;
import com.intellisupport.ai.orchestrator.Tools.RefundTools;
import com.intellisupport.ai.orchestrator.guardrails.InputGuardrail;
import com.intellisupport.ai.orchestrator.guardrails.OutputGuardrail;
import com.intellisupport.ai.orchestrator.guardrails.PromptInjectionGuardrail;
import com.intellisupport.ai.orchestrator.rag.service.RagAnswerService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class AiService {

    private final ChatClient chatClient;
    private final IntentClassifier intentClassifier;
    private final IntentRouter intentRouter;

    private final PaymentTools paymentTools;
    private final RefundTools refundTools;
    private final OrderTools orderTools;

    private final InputGuardrail inputGuardrail;
    private final PromptInjectionGuardrail promptInjectionGuardrail;

    private final RagAnswerService ragAnswerService;
    private final OutputGuardrail outputGuardrail;

    public AiService(
            @Qualifier("conversationChatClient") ChatClient chatClient,
            IntentClassifier intentClassifier,
            IntentRouter intentRouter,
            PaymentTools paymentTools,
            RefundTools refundTools,
            OrderTools orderTools,
            InputGuardrail inputGuardrail,
            PromptInjectionGuardrail promptInjectionGuardrail,
            RagAnswerService ragAnswerService, OutputGuardrail outputGuardrail) {

        this.chatClient = chatClient;
        this.intentClassifier = intentClassifier;
        this.intentRouter = intentRouter;

        this.paymentTools = paymentTools;
        this.refundTools = refundTools;
        this.orderTools = orderTools;

        this.inputGuardrail = inputGuardrail;
        this.promptInjectionGuardrail = promptInjectionGuardrail;

        this.ragAnswerService = ragAnswerService;
        this.outputGuardrail = outputGuardrail;
    }

    public String chat(String message, String conversationId) {

        if (conversationId == null || conversationId.isBlank()) {
            throw new IllegalArgumentException(
                    "Conversation ID cannot be empty"
            );
        }

        // Step 1: Validate customer input
        log.info("Input received | Length: {} | Is blank: {}",
                message == null ? null : message.length(),
                message == null || message.isBlank());

        try {
            inputGuardrail.validate(message);
        } catch (IllegalArgumentException exception) {
            log.warn("Input validation failed: {}", exception.getMessage());
            return exception.getMessage();
        }

        // Step 2: Detect prompt injection attempts
        if (promptInjectionGuardrail.isInjectionAttempt(message)) {

            log.warn("Potential prompt injection attempt detected");

            return "Your message contains instructions that I cannot process. "
                    + "Please submit a valid customer support request.";
        }

        log.info("Input guardrails passed");

        // Step 3: Classify customer intent
        ChatResponse classification =
                intentClassifier.classify(message);

        // Step 4: Validate classification
        if (classification == null ||
                classification.getIntent() == null) {

            log.warn("Intent classification failed");

            return "Sorry, I couldn't understand your request.";
        }

        // Step 5: Log classification details
        log.info("Detected Intent: {}", classification.getIntent());
        log.info("Confidence: {}", classification.getConfidence());

        // Step 6: Confidence validation
        if (classification.getConfidence() < 0.70) {

            log.warn("Low classification confidence");

            return "Could you please clarify your request?";
        }

        // Step 7: Route customer request
        String destination = intentRouter.route(classification);

        log.info("Selected Destination: {}", destination);

        // Step 8: Execute workflow
        String response;

        switch (destination) {

            case "PAYMENT_SERVICE":

                log.info("Executing Payment Service workflow");

                response = chatClient.prompt()
                        .system(SystemPrompts.PAYMENT_SUPPORT)
                        .user(message)
                        .tools(paymentTools)
                        .advisors(a -> a.param(
                                ChatMemory.CONVERSATION_ID,
                                conversationId
                        ))
                        .call()
                        .content();
                break;

            case "REFUND_SERVICE":

                log.info("Executing Refund Service workflow");

                response = chatClient.prompt()
                        .system(SystemPrompts.REFUND_SUPPORT)
                        .user(message)
                        .tools(refundTools)
                        .advisors(a -> a.param(
                                ChatMemory.CONVERSATION_ID,
                                conversationId
                        ))
                        .call()
                        .content();
                break;

            case "ORDER_SERVICE":

                log.info("Executing Order Service workflow");

                response = chatClient.prompt()
                        .system(SystemPrompts.ORDER_SUPPORT)
                        .user(message)
                        .tools(orderTools)
                        .advisors(a -> a.param(
                                ChatMemory.CONVERSATION_ID,
                                conversationId
                        ))
                        .call()
                        .content();
                break;

            case "RAG_ENGINE":

                log.info("Executing RAG knowledge retrieval workflow");

                response = ragAnswerService.generateAnswer(message);
                break;

            case "LLM":

                log.info("Executing General LLM workflow");

                response = chatClient.prompt()
                        .system(SystemPrompts.GENERAL_CHAT)
                        .user(message)
                        .advisors(a -> a.param(
                                ChatMemory.CONVERSATION_ID,
                                conversationId
                        ))
                        .call()
                        .content();
                break;

            case "FALLBACK":

                log.warn("Request routed to fallback");

                return "I'm sorry, I couldn't identify your request. Could you rephrase it?";

            default:

                log.info(
                        "Service integration not implemented for: {}",
                        destination
                );

                return "Your request has been identified as "
                        + classification.getIntent()
                        + ". The corresponding service integration is not implemented yet.";
        }

        // Step 9: Validate AI-generated output
        log.info("Validating AI response");

        String validatedResponse = outputGuardrail.validate(response);

        log.info("Output guardrail validation completed");

        return validatedResponse;
    }

}
