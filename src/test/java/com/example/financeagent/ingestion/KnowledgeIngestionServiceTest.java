package com.example.financeagent.ingestion;

import com.example.financeagent.config.FinanceAgentProperties;
import com.example.financeagent.domain.ChunkRecord;
import com.example.financeagent.domain.IngestRequest;
import com.example.financeagent.domain.IngestResponse;
import com.example.financeagent.domain.KnowledgeDomain;
import com.example.financeagent.llm.EmbeddingGateway;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KnowledgeIngestionServiceTest {

    @Test
    void rejectsNonMarkdownInput() {
        KnowledgeIngestionService service = new KnowledgeIngestionService(
                properties(),
                new InMemoryKnowledgeRepository(),
                new StructuredChunker(),
                new StubVectorStore(),
                new StubEmbeddingGateway()
        );

        IngestResponse response = service.ingest(new IngestRequest("policy.txt", KnowledgeDomain.POLICY_FLOW, "text"));

        assertEquals("failed", response.getStatus());
        assertEquals(0, response.getChunkCount());
    }

    @Test
    void ingestsMarkdownIntoVectorStore() {
        StubVectorStore vectorStore = new StubVectorStore();
        KnowledgeIngestionService service = new KnowledgeIngestionService(
                properties(),
                new InMemoryKnowledgeRepository(),
                new StructuredChunker(),
                vectorStore,
                new StubEmbeddingGateway()
        );

        IngestResponse response = service.ingest(new IngestRequest(
                "policy.md",
                KnowledgeDomain.POLICY_FLOW,
                "# Policy\n## Hotel\n| City | Limit |\n| --- | --- |\n| Shanghai | 500 |"
        ));

        assertEquals("indexed", response.getStatus());
        assertTrue(response.getChunkCount() > 0);
        assertTrue(vectorStore.ensureCollectionsCalled);
        assertEquals(response.getChunkCount(), vectorStore.lastUpsertCount);
    }

    private FinanceAgentProperties properties() {
        FinanceAgentProperties properties = new FinanceAgentProperties();
        properties.setLlmBaseUrl("https://example.com/v1");
        properties.setLlmApiKey("test-key");
        return properties;
    }

    private static class StubEmbeddingGateway implements EmbeddingGateway {

        @Override
        public List<List<Double>> embedTexts(List<String> texts) {
            return texts.stream()
                    .map(text -> List.of(0.1, 0.2, 0.3))
                    .toList();
        }
    }

    private static class StubVectorStore implements KnowledgeVectorStore {

        private boolean ensureCollectionsCalled;
        private int lastUpsertCount;

        @Override
        public void ensureCollections() {
            ensureCollectionsCalled = true;
        }

        @Override
        public int upsertChunks(KnowledgeDomain domain, List<ChunkRecord> chunks, List<List<Double>> vectors) {
            lastUpsertCount = chunks.size();
            return chunks.size();
        }

        @Override
        public List<com.example.financeagent.domain.RetrievedChunk> search(KnowledgeDomain domain, List<Double> queryVector, int topK) {
            return List.of();
        }
    }
}
