package com.example.financeagent.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class IngestRequest {

    @NotBlank
    private String filename;
    @NotNull
    private KnowledgeDomain domain;
    @NotBlank
    private String content;

    public IngestRequest() {
    }

    public IngestRequest(String filename, KnowledgeDomain domain, String content) {
        this.filename = filename;
        this.domain = domain;
        this.content = content;
    }

    public String getFilename() {
        return filename;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }

    public KnowledgeDomain getDomain() {
        return domain;
    }

    public void setDomain(KnowledgeDomain domain) {
        this.domain = domain;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
