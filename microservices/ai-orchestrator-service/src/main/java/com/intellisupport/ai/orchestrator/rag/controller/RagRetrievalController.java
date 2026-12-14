package com.intellisupport.ai.orchestrator.rag.controller;

import com.intellisupport.ai.orchestrator.rag.retrieval.RagRetrievalService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.ai.document.Document;

import java.util.List;

@RestController
@RequestMapping("/api/rag")
public class RagRetrievalController {

    private final RagRetrievalService retrievalService;

    public RagRetrievalController(RagRetrievalService retrievalService) {
        this.retrievalService = retrievalService;
    }

    @PostMapping("/search")
    public ResponseEntity<List<SearchResult>> searchKnowledgeBase(
            @RequestBody SearchRequest request) {

        if (request.query() == null || request.query().isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        List<Document> documents =
                retrievalService.searchKnowledgeBase(request.query());

        List<SearchResult> results = documents.stream()
                .map(document -> new SearchResult(
                        document.getId(),
                        document.getText(),
                        document.getMetadata()
                ))
                .toList();

        return ResponseEntity.ok(results);
    }

    public record SearchRequest(String query) {}

    public record SearchResult(
            String id,
            String content,
            java.util.Map<String, Object> metadata
    ) {}
}