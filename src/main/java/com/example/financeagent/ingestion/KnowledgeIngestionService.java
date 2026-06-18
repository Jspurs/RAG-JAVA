package com.example.financeagent.ingestion;

import com.example.financeagent.config.ChunkingSettings;
import com.example.financeagent.config.FinanceAgentProperties;
import com.example.financeagent.domain.ChunkRecord;
import com.example.financeagent.domain.IngestRequest;
import com.example.financeagent.domain.IngestResponse;
import com.example.financeagent.domain.KnowledgeDomain;
import com.example.financeagent.llm.EmbeddingGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

public class KnowledgeIngestionService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeIngestionService.class);

    private final FinanceAgentProperties properties;
    private final KnowledgeRepository repository;
    private final StructuredChunker chunker;
    private final KnowledgeVectorStore vectorStore;
    private final EmbeddingGateway embeddingGateway;

    public KnowledgeIngestionService(
            FinanceAgentProperties properties,
            KnowledgeRepository repository,
            StructuredChunker chunker,
            KnowledgeVectorStore vectorStore,
            EmbeddingGateway embeddingGateway
    ) {
        this.properties = properties;
        this.repository = repository;
        this.chunker = chunker;
        this.vectorStore = vectorStore;
        this.embeddingGateway = embeddingGateway;
    }

    public IngestResponse ingest(IngestRequest request) {
        String taskId = "ingest:" + request.getDomain().name().toLowerCase() + ":" + request.getFilename();
        log.info("Starting knowledge ingestion: taskId={}, domain={}, filename={}", taskId, request.getDomain(), request.getFilename());
        repository.setTaskStatus(taskId, "running", "寮€濮嬪鐞嗘枃妗?");
        if (!request.getFilename().toLowerCase().endsWith(".md")) {
            log.warn("Rejected non-markdown document: taskId={}, filename={}", taskId, request.getFilename());
            repository.setTaskStatus(taskId, "failed", "褰撳墠闃舵浠呮敮鎸?Markdown 鏂囨。");
            return new IngestResponse("", 0, request.getDomain(), "failed", "褰撳墠闃舵浠呮敮鎸?Markdown 鏂囨。");
        }

        try {
            ChunkingSettings chunking = request.getDomain() == KnowledgeDomain.POLICY_FLOW
                    ? properties.getPolicyChunking()
                    : properties.getMetricChunking();
            String documentId = repository.upsertDocument(request.getFilename(), request.getDomain(), request.getContent()).getDocumentId();
            List<ChunkRecord> chunks = chunker.chunk(
                    request.getContent(),
                    new ChunkContext(request.getDomain(), documentId, request.getFilename(), chunking)
            );
            log.info("Chunking completed: taskId={}, documentId={}, chunkCount={}", taskId, documentId, chunks.size());
            List<List<Double>> vectors = embeddingGateway.embedTexts(extractTexts(chunks));
            vectorStore.ensureCollections();
            int count = vectorStore.upsertChunks(request.getDomain(), chunks, vectors);
            log.info("Knowledge ingestion indexed chunks: taskId={}, documentId={}, indexedCount={}", taskId, documentId, count);
            repository.setTaskStatus(taskId, "indexed", "宸插啓鍏?" + count + " 涓垏鐗?");
            return new IngestResponse(documentId, count, request.getDomain(), "indexed", "鏂囨。宸插叆搴?");
        } catch (RuntimeException exception) {
            log.warn("Knowledge ingestion failed: taskId={}, message={}", taskId, exception.getMessage());
            repository.setTaskStatus(taskId, "failed", exception.getMessage());
            return new IngestResponse("", 0, request.getDomain(), "failed", exception.getMessage());
        }
    }

    private List<String> extractTexts(List<ChunkRecord> chunks) {
        List<String> texts = new ArrayList<String>();
        for (ChunkRecord chunk : chunks) {
            texts.add(chunk.getText());
        }
        return texts;
    }
}
