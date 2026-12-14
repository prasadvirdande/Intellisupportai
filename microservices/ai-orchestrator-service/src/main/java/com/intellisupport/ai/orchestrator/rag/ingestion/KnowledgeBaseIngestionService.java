package com.intellisupport.ai.orchestrator.rag.ingestion;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.markdown.MarkdownDocumentReader;
import org.springframework.ai.reader.markdown.config.MarkdownDocumentReaderConfig;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class KnowledgeBaseIngestionService {

    private final VectorStore vectorStore;
    private final JdbcTemplate jdbcTemplate;
    private final TokenTextSplitter textSplitter;

    public KnowledgeBaseIngestionService(
            VectorStore vectorStore,
            JdbcTemplate jdbcTemplate) {

        this.vectorStore = vectorStore;
        this.jdbcTemplate = jdbcTemplate;

        this.textSplitter = TokenTextSplitter.builder()
                .withChunkSize(500)
                .withMinChunkSizeChars(100)
                .withMinChunkLengthToEmbed(10)
                .withMaxNumChunks(10000)
                .withKeepSeparator(true)
                .build();
    }

    @Transactional(rollbackFor = Exception.class)
    public int ingestKnowledgeBase() throws IOException {

        Resource[] resources =
                new PathMatchingResourcePatternResolver()
                        .getResources("classpath*:knowledge-base/*.md");

        if (resources.length == 0) {
            throw new IllegalStateException(
                    "No Markdown documents found"
            );
        }

        Set<String> sourceFiles = new LinkedHashSet<>();
        Set<String> changedSources = new LinkedHashSet<>();

        Map<String, String> currentHashes = new HashMap<>();

        List<Document> documents = new ArrayList<>();

        // 1. Detect new and modified documents

        for (Resource resource : resources) {

            String source = resource.getFilename();

            if (source == null) {
                continue;
            }

            sourceFiles.add(source);

            String currentHash = calculateSHA256(resource);
            currentHashes.put(source, currentHash);

            String existingHash = getExistingHash(source);

            if (currentHash.equals(existingHash)) {
                log.info("Skipping unchanged document: {}", source);
                continue;
            }

            log.info("Processing new or modified document: {}", source);

            changedSources.add(source);

            MarkdownDocumentReaderConfig config =
                    MarkdownDocumentReaderConfig.builder()
                            .withHorizontalRuleCreateDocument(true)
                            .withIncludeCodeBlock(false)
                            .withIncludeBlockquote(false)
                            .withAdditionalMetadata("source", source)
                            .build();

            List<Document> extractedDocuments =
                    new MarkdownDocumentReader(resource, config).get();

            if (extractedDocuments.isEmpty()) {
                throw new IllegalStateException(
                        "No content extracted from: " + source
                );
            }

            documents.addAll(extractedDocuments);
        }

        if (sourceFiles.isEmpty()) {
            throw new IllegalStateException(
                    "No valid Markdown filenames found"
            );
        }

        // 2. Split changed documents and enrich metadata

        List<Document> chunks = documents.isEmpty()
                ? new ArrayList<>()
                : textSplitter.apply(documents);

        if (!documents.isEmpty() && chunks.isEmpty()) {
            throw new IllegalStateException(
                    "No chunks generated"
            );
        }

        enrichChunkMetadata(chunks);

        // 3. Remove previous vectors for changed documents

        int deletedRecords = 0;

        for (String source : changedSources) {

            deletedRecords += jdbcTemplate.update(
                    """
                    DELETE FROM vector_store
                    WHERE metadata ->> 'source' = ?
                    """,
                    source
            );
        }

        // 4. Remove vectors belonging to deleted documents

        String placeholders = String.join(
                ",",
                Collections.nCopies(sourceFiles.size(), "?")
        );

        int staleRecords = jdbcTemplate.update(
                """
                DELETE FROM vector_store
                WHERE metadata ->> 'source' IS NOT NULL
                AND metadata ->> 'source' NOT IN (%s)
                """.formatted(placeholders),
                sourceFiles.toArray()
        );

        // 5. Store embeddings for changed documents

        if (!chunks.isEmpty()) {
            vectorStore.add(chunks);
        }

        // 6. Update document tracking information

        Map<String, Integer> chunkCounts = countChunksBySource(chunks);

        for (String source : changedSources) {

            jdbcTemplate.update(
                    """
                    INSERT INTO knowledge_document_state
                        (source, content_hash, chunk_count, updated_at)
                    VALUES (?, ?, ?, CURRENT_TIMESTAMP)
                    ON CONFLICT (source)
                    DO UPDATE SET
                        content_hash = EXCLUDED.content_hash,
                        chunk_count = EXCLUDED.chunk_count,
                        updated_at = CURRENT_TIMESTAMP
                    """,
                    source,
                    currentHashes.get(source),
                    chunkCounts.getOrDefault(source, 0)
            );
        }

        // 7. Remove deleted documents from tracking

        jdbcTemplate.update(
                """
                DELETE FROM knowledge_document_state
                WHERE source NOT IN (%s)
                """.formatted(placeholders),
                sourceFiles.toArray()
        );

        log.info(
                "Ingestion completed | Changed: {} | Skipped: {} | " +
                        "New chunks: {} | Deleted vectors: {} | Stale vectors: {}",
                changedSources.size(),
                sourceFiles.size() - changedSources.size(),
                chunks.size(),
                deletedRecords,
                staleRecords
        );

        return chunks.size();
    }

    // Retrieve previously stored document hash

    private String getExistingHash(String source) {

        List<String> hashes = jdbcTemplate.queryForList(
                """
                SELECT content_hash
                FROM knowledge_document_state
                WHERE source = ?
                """,
                String.class,
                source
        );

        return hashes.isEmpty() ? null : hashes.get(0);
    }

    // Generate SHA-256 content hash

    private String calculateSHA256(Resource resource) throws IOException {

        try {

            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            try (var inputStream = resource.getInputStream()) {
                digest.update(inputStream.readAllBytes());
            }

            return HexFormat.of().formatHex(digest.digest());

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "SHA-256 algorithm unavailable",
                    exception
            );
        }
    }

    // Determine business category

    private String determineCategory(String source) {

        String filename = source.toLowerCase(Locale.ROOT);

        if (filename.contains("payment")) return "PAYMENT";
        if (filename.contains("refund")) return "REFUND";

        if (filename.contains("return")
                || filename.contains("replacement")) {
            return "RETURNS";
        }

        if (filename.contains("warranty")) return "WARRANTY";
        if (filename.contains("shipping")) return "SHIPPING";
        if (filename.contains("product")) return "PRODUCT";

        return "GENERAL";
    }

    // Enrich chunk metadata

    private void enrichChunkMetadata(List<Document> chunks) {

        Map<String, Integer> totalChunks = countChunksBySource(chunks);
        Map<String, Integer> indexes = new HashMap<>();

        for (Document chunk : chunks) {

            Map<String, Object> metadata = chunk.getMetadata();

            String source = (String) metadata.get("source");

            if (source == null || source.isBlank()) {
                throw new IllegalStateException(
                        "Missing source metadata"
                );
            }

            if (metadata.get("title") == null) {
                throw new IllegalStateException(
                        "Missing title metadata: " + source
                );
            }

            int index = indexes.getOrDefault(source, 0);

            metadata.put("category", determineCategory(source));
            metadata.put("chunk_index", index);
            metadata.put("total_chunks", totalChunks.get(source));

            indexes.put(source, index + 1);
        }
    }

    // Count chunks per source document

    private Map<String, Integer> countChunksBySource(
            List<Document> chunks) {

        Map<String, Integer> counts = new HashMap<>();

        for (Document chunk : chunks) {

            String source = (String) chunk.getMetadata().get("source");

            if (source == null || source.isBlank()) {
                throw new IllegalStateException(
                        "Missing source metadata"
                );
            }

            counts.merge(source, 1, Integer::sum);
        }

        return counts;
    }
}