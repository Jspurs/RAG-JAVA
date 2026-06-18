package com.example.financeagent.domain;

public class IngestResponse {

    private String documentId;
    private int chunkCount;
    private KnowledgeDomain domain;
    private String status;
    private String message;

    public IngestResponse() {
    }

    public IngestResponse(String documentId, int chunkCount, KnowledgeDomain domain, String status, String message) {
        this.documentId = documentId;
        this.chunkCount = chunkCount;
        this.domain = domain;
        this.status = status;
        this.message = message;
    }

    public String getDocumentId() {
        return documentId;
    }

    public void setDocumentId(String documentId) {
        this.documentId = documentId;
    }

    public int getChunkCount() {
        return chunkCount;
    }

    public void setChunkCount(int chunkCount) {
        this.chunkCount = chunkCount;
    }

    public KnowledgeDomain getDomain() {
        return domain;
    }

    public void setDomain(KnowledgeDomain domain) {
        this.domain = domain;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
