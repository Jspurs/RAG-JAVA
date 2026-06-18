package com.example.financeagent.domain;

import jakarta.validation.constraints.NotBlank;

public class ChatRequest {

    @NotBlank
    private String query;
    private String threadId;

    public ChatRequest() {
    }

    public ChatRequest(String query, String threadId) {
        this.query = query;
        this.threadId = threadId;
    }

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
    }

    public String getThreadId() {
        return threadId;
    }

    public void setThreadId(String threadId) {
        this.threadId = threadId;
    }
}
