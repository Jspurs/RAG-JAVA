package com.example.financeagent.domain;

import java.time.Instant;

public class KnowledgeTaskStatus {

    private final String taskId;
    private final String status;
    private final String message;
    private final Instant updatedAt;

    public KnowledgeTaskStatus(String taskId, String status, String message, Instant updatedAt) {
        this.taskId = taskId;
        this.status = status;
        this.message = message;
        this.updatedAt = updatedAt;
    }

    public String getTaskId() {
        return taskId;
    }

    public String getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
