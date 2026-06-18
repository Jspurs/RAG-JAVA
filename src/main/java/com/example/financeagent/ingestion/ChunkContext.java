package com.example.financeagent.ingestion;

import com.example.financeagent.config.ChunkingSettings;
import com.example.financeagent.domain.KnowledgeDomain;

public class ChunkContext {

    private final KnowledgeDomain domain;
    private final String documentId;
    private final String filename;
    private final ChunkingSettings settings;

    public ChunkContext(KnowledgeDomain domain, String documentId, String filename, ChunkingSettings settings) {
        this.domain = domain;
        this.documentId = documentId;
        this.filename = filename;
        this.settings = settings;
    }

    public KnowledgeDomain getDomain() {
        return domain;
    }

    public String getDocumentId() {
        return documentId;
    }

    public String getFilename() {
        return filename;
    }

    public ChunkingSettings getSettings() {
        return settings;
    }
}
