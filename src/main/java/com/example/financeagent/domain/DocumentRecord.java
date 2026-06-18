package com.example.financeagent.domain;

import java.time.Instant;

public class DocumentRecord {

    private final String documentId;
    private final String filename;
    private final KnowledgeDomain domain;
    private final String checksum;
    private final Instant createdAt;
    private final Instant updatedAt;

    public DocumentRecord(String documentId, String filename, KnowledgeDomain domain, String checksum, Instant createdAt, Instant updatedAt) {
        this.documentId = documentId;
        this.filename = filename;
        this.domain = domain;
        this.checksum = checksum;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getDocumentId() {
        return documentId;
    }

    public String getFilename() {
        return filename;
    }

    public KnowledgeDomain getDomain() {
        return domain;
    }

    public String getChecksum() {
        return checksum;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
