package com.intellisupport.ai.orchestrator.rag.retrieval;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class RagRetrievalService {

    private static final int TOP_K = 5;
    private static final int RRF_K = 60;

    private static final TypeReference<Map<String, Object>> METADATA_TYPE =
            new TypeReference<>() {};

    private final VectorStore vectorStore;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public RagRetrievalService(
            VectorStore vectorStore,
            JdbcTemplate jdbcTemplate,
            ObjectMapper objectMapper) {

        this.vectorStore = vectorStore;
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public List<Document> searchKnowledgeBase(String query) {

        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException(
                    "Search query cannot be empty"
            );
        }

        // 1. Semantic search

        SearchRequest searchRequest = SearchRequest.builder()
                .query(query)
                .topK(TOP_K)
                .similarityThreshold(0.30)
                .build();

        List<Document> semanticResults =
                vectorStore.similaritySearch(searchRequest);

        // 2. Keyword search

        List<Document> keywordResults = searchByKeyword(query);

        // 3. Prepare ranking data

        Map<String, Document> documents = new LinkedHashMap<>();

        Map<String, Double> scores = new HashMap<>();

        Map<String, Integer> semanticRanks = new HashMap<>();

        Map<String, Integer> keywordRanks = new HashMap<>();

        // 4. Apply Reciprocal Rank Fusion

        mergeResults(
                semanticResults,
                documents,
                scores,
                semanticRanks
        );

        mergeResults(
                keywordResults,
                documents,
                scores,
                keywordRanks
        );

        // 5. Sort and select top results

        List<Map.Entry<String, Double>> rankedResults =
                scores.entrySet()
                        .stream()
                        .sorted(
                                Map.Entry.<String, Double>comparingByValue()
                                        .reversed()
                        )
                        .limit(TOP_K)
                        .toList();

        // 6. Log retrieval statistics

        log.info(
                "Hybrid retrieval completed | Semantic results: {} | Keyword results: {} | Unique documents: {} | Returned: {}",
                semanticResults.size(),
                keywordResults.size(),
                documents.size(),
                rankedResults.size()
        );

        // 7. Log individual document rankings

        for (Map.Entry<String, Double> entry : rankedResults) {

            String documentId = entry.getKey();

            Document document = documents.get(documentId);

            Integer semanticRank = semanticRanks.get(documentId);

            Integer keywordRank = keywordRanks.get(documentId);

            String source = String.valueOf(
                    document.getMetadata().get("source")
            );

            String title = String.valueOf(
                    document.getMetadata().get("title")
            );

            String retrievalSource;

            if (semanticRank != null && keywordRank != null) {
                retrievalSource = "SEMANTIC + KEYWORD";
            } else if (semanticRank != null) {
                retrievalSource = "SEMANTIC";
            } else {
                retrievalSource = "KEYWORD";
            }

            log.debug(
                    "Document ID: {} | Source: {} | Section: {} | Retrieval: {} | Semantic Rank: {} | Keyword Rank: {} | RRF Score: {}",
                    documentId,
                    source,
                    title,
                    retrievalSource,
                    semanticRank,
                    keywordRank,
                    entry.getValue()
            );
        }

        return rankedResults.stream()
                .map(entry -> documents.get(entry.getKey()))
                .toList();
    }

    // PostgreSQL full-text search

    private List<Document> searchByKeyword(String query) {

        return jdbcTemplate.query(
                """
                SELECT
                    id::text AS id,
                    content,
                    metadata::text AS metadata
                FROM vector_store
                WHERE to_tsvector('english', content)
                    @@ websearch_to_tsquery('english', ?)
                ORDER BY ts_rank_cd(
                    to_tsvector('english', content),
                    websearch_to_tsquery('english', ?)
                ) DESC
                LIMIT ?
                """,
                (rs, rowNum) -> {

                    Map<String, Object> metadata;

                    try {
                        metadata = objectMapper.readValue(
                                rs.getString("metadata"),
                                METADATA_TYPE
                        );

                    } catch (JsonProcessingException e) {
                        throw new IllegalStateException(
                                "Unable to parse document metadata",
                                e
                        );
                    }

                    return new Document(
                            rs.getString("id"),
                            rs.getString("content"),
                            metadata
                    );
                },
                query,
                query,
                TOP_K
        );
    }

    // Reciprocal Rank Fusion

    private void mergeResults(
            List<Document> results,
            Map<String, Document> documents,
            Map<String, Double> scores,
            Map<String, Integer> ranks) {

        for (int i = 0; i < results.size(); i++) {

            Document document = results.get(i);

            String documentId = document.getId();

            documents.putIfAbsent(documentId, document);

            ranks.putIfAbsent(documentId, i + 1);

            double rankScore = 1.0 / (RRF_K + i + 1);

            scores.merge(
                    documentId,
                    rankScore,
                    Double::sum
            );
        }
    }
}