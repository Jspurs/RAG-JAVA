package com.example.financeagent.ingestion;

import com.example.financeagent.domain.DocumentRecord;
import com.example.financeagent.domain.KnowledgeDomain;
import com.example.financeagent.domain.KnowledgeTaskStatus;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryKnowledgeRepository implements KnowledgeRepository {

    private final Map<String, DocumentRecord> documents = new ConcurrentHashMap<String, DocumentRecord>();
    private final Map<String, KnowledgeTaskStatus> tasks = new ConcurrentHashMap<String, KnowledgeTaskStatus>();

    @Override
    public DocumentRecord upsertDocument(String filename, KnowledgeDomain domain, String content) {
        Instant now = Instant.now();
        String documentId = domain.name().toLowerCase() + ":" + filename;
        DocumentRecord document = new DocumentRecord(documentId, filename, domain, checksum(content), now, now);
        documents.put(documentId, document);
        return document;
    }

    @Override
    public void setTaskStatus(String taskId, String status, String message) {
        tasks.put(taskId, new KnowledgeTaskStatus(taskId, status, message, Instant.now()));
    }

    @Override
    public KnowledgeTaskStatus getTaskStatus(String taskId) {
        return tasks.get(taskId);
    }

    private String checksum(String content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(content.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            for (byte value : hashed) {
                builder.append(String.format("%02x", value));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
