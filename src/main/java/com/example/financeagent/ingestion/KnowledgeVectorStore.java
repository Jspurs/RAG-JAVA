package com.example.financeagent.ingestion;

import com.example.financeagent.domain.ChunkRecord;
import com.example.financeagent.domain.KnowledgeDomain;
import com.example.financeagent.domain.RetrievedChunk;

import java.util.List;

public interface KnowledgeVectorStore {

    void ensureCollections();

    int upsertChunks(KnowledgeDomain domain, List<ChunkRecord> chunks, List<List<Double>> vectors);

    List<RetrievedChunk> search(KnowledgeDomain domain, List<Double> queryVector, int topK);
}
