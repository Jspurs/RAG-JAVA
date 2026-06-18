package com.example.financeagent.api;

import com.example.financeagent.domain.IngestRequest;
import com.example.financeagent.domain.IngestResponse;
import com.example.financeagent.ingestion.KnowledgeIngestionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/v1/knowledge")
public class KnowledgeController {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeController.class);

    private final KnowledgeIngestionService knowledgeIngestionService;

    public KnowledgeController(KnowledgeIngestionService knowledgeIngestionService) {
        this.knowledgeIngestionService = knowledgeIngestionService;
    }

    @PostMapping("/ingest")
    public IngestResponse ingest(@Valid @RequestBody IngestRequest request) {
        log.info(
                "Received ingest request: filename={}, domain={}, contentLength={}",
                request.getFilename(),
                request.getDomain(),
                request.getContent() == null ? 0 : request.getContent().length()
        );
        IngestResponse response = knowledgeIngestionService.ingest(request);
        log.info(
                "Completed ingest request: filename={}, domain={}, status={}, chunkCount={}, documentId={}",
                request.getFilename(),
                request.getDomain(),
                response.getStatus(),
                response.getChunkCount(),
                response.getDocumentId()
        );
        return response;
    }
}
