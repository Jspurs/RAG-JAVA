package com.example.financeagent.domain;

import java.util.ArrayList;
import java.util.List;

public class ChunkRecord {

    private final String chunkId;
    private final String documentId;
    private final String documentName;
    private final KnowledgeDomain domain;
    private final ChunkType chunkType;
    private final String text;
    private final List<String> titlePath;
    private final String citationText;
    private final List<String> keywords;

    public ChunkRecord(
            String chunkId,
            String documentId,
            String documentName,
            KnowledgeDomain domain,
            ChunkType chunkType,
            String text,
            List<String> titlePath,
            String citationText,
            List<String> keywords
    ) {
        this.chunkId = chunkId;
        this.documentId = documentId;
        this.documentName = documentName;
        this.domain = domain;
        this.chunkType = chunkType;
        this.text = text;
        this.titlePath = new ArrayList<String>(titlePath);
        this.citationText = citationText;
        this.keywords = new ArrayList<String>(keywords);
    }

    public String getChunkId() {
        return chunkId;
    }

    public String getDocumentId() {
        return documentId;
    }

    public String getDocumentName() {
        return documentName;
    }

    public KnowledgeDomain getDomain() {
        return domain;
    }

    public ChunkType getChunkType() {
        return chunkType;
    }

    public String getText() {
        return text;
    }

    public List<String> getTitlePath() {
        return titlePath;
    }

    public String getCitationText() {
        return citationText;
    }

    public List<String> getKeywords() {
        return keywords;
    }
}
