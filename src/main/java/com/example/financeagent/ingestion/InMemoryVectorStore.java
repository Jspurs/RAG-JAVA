package com.example.financeagent.ingestion;

import com.example.financeagent.domain.ChunkRecord;
import com.example.financeagent.domain.KnowledgeDomain;
import com.example.financeagent.domain.RetrievedChunk;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class InMemoryVectorStore implements KnowledgeVectorStore {

    private final Map<KnowledgeDomain, List<StoredChunk>> points = new EnumMap<KnowledgeDomain, List<StoredChunk>>(KnowledgeDomain.class);

    public InMemoryVectorStore() {
        points.put(KnowledgeDomain.POLICY_FLOW, new ArrayList<StoredChunk>());
        points.put(KnowledgeDomain.METRICS, new ArrayList<StoredChunk>());
    }

    @Override
    public void ensureCollections() {
    }

    @Override
    public int upsertChunks(KnowledgeDomain domain, List<ChunkRecord> chunks, List<List<Double>> vectors) {
        List<StoredChunk> stored = new ArrayList<StoredChunk>();
        for (int index = 0; index < chunks.size(); index++) {
            ChunkRecord chunk = chunks.get(index);
            stored.add(new StoredChunk(chunk, vectors.get(index)));
        }
        points.put(domain, stored);
        return stored.size();
    }

    @Override
    public List<RetrievedChunk> search(KnowledgeDomain domain, List<Double> queryVector, int topK) {
        List<RetrievedChunk> hits = new ArrayList<RetrievedChunk>();
        for (StoredChunk stored : points.get(domain)) {
            double score = dot(queryVector, stored.vector);
            hits.add(new RetrievedChunk(
                    stored.chunk.getDocumentId(),
                    stored.chunk.getDocumentName(),
                    stored.chunk.getDomain(),
                    stored.chunk.getChunkType(),
                    stored.chunk.getText(),
                    stored.chunk.getTitlePath(),
                    stored.chunk.getCitationText(),
                    stored.chunk.getKeywords(),
                    score,
                    score
            ));
        }
        hits.sort((left, right) -> Double.compare(right.getVectorScore(), left.getVectorScore()));
        return hits.subList(0, Math.min(topK, hits.size()));
    }

    private double dot(List<Double> left, List<Double> right) {
        double score = 0.0;
        int max = Math.min(left.size(), right.size());
        for (int index = 0; index < max; index++) {
            score += left.get(index) * right.get(index);
        }
        return score;
    }

    private static class StoredChunk {
        private final ChunkRecord chunk;
        private final List<Double> vector;

        private StoredChunk(ChunkRecord chunk, List<Double> vector) {
            this.chunk = chunk;
            this.vector = vector;
        }
    }
}
