package com.intellisupport.ai.orchestrator.Controller;

import com.intellisupport.ai.orchestrator.DTO.ChatRequest;
import com.intellisupport.ai.orchestrator.Service.AiService;
import com.intellisupport.ai.orchestrator.rag.ingestion.KnowledgeBaseIngestionService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/ai/v1/chat")
public class AiController {

    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    @PostMapping
    public ResponseEntity<String> chat(
            @Valid @RequestBody ChatRequest request) {

        String response = aiService.chat(
                request.message(),
                request.conversationId()
        );

        return ResponseEntity.ok(response);
    }

    @RestController
    @RequestMapping("/api/rag")
    public static class RagIngestionController {

        private final KnowledgeBaseIngestionService ingestionService;

        public RagIngestionController(
                KnowledgeBaseIngestionService ingestionService) {
            this.ingestionService = ingestionService;
        }

        @PostMapping("/ingest")
        public ResponseEntity<Map<String, Object>> ingestKnowledgeBase()
                throws IOException {

            int totalChunks = ingestionService.ingestKnowledgeBase();

            return ResponseEntity.ok(
                    Map.of(
                            "success", true,
                            "message", "Knowledge base ingested successfully",
                            "totalChunks", totalChunks
                    )
            );
        }
    }
}