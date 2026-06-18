package com.example.financeagent.ingestion;

import com.example.financeagent.domain.DocumentRecord;
import com.example.financeagent.domain.KnowledgeDomain;
import com.example.financeagent.domain.KnowledgeTaskStatus;

public interface KnowledgeRepository {

    DocumentRecord upsertDocument(String filename, KnowledgeDomain domain, String content);

    void setTaskStatus(String taskId, String status, String message);

    KnowledgeTaskStatus getTaskStatus(String taskId);
}
