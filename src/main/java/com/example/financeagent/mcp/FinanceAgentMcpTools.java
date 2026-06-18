package com.example.financeagent.mcp;

import com.example.financeagent.domain.ChatRequest;
import com.example.financeagent.domain.ChatResponse;
import com.example.financeagent.domain.IngestRequest;
import com.example.financeagent.domain.IngestResponse;
import com.example.financeagent.domain.KnowledgeDomain;
import com.example.financeagent.ingestion.KnowledgeIngestionService;
import com.example.financeagent.runtime.FinanceAgentService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class FinanceAgentMcpTools {

    private final FinanceAgentService financeAgentService;
    private final KnowledgeIngestionService knowledgeIngestionService;

    public FinanceAgentMcpTools(
            FinanceAgentService financeAgentService,
            KnowledgeIngestionService knowledgeIngestionService
    ) {
        this.financeAgentService = financeAgentService;
        this.knowledgeIngestionService = knowledgeIngestionService;
    }

    @Tool(name = "finance_chat", description = "Answer finance policy and metric questions with the existing agent service.")
    public ChatResponse financeChat(
            @ToolParam(description = "User finance question in natural language.") String query,
            @ToolParam(required = false, description = "Optional conversation thread identifier for follow-up turns.") String threadId
    ) {
        return financeAgentService.chat(new ChatRequest(query, StringUtils.hasText(threadId) ? threadId : null));
    }

    @Tool(name = "knowledge_ingest_markdown", description = "Ingest a markdown knowledge document into the existing vector knowledge base.")
    public IngestResponse knowledgeIngestMarkdown(
            @ToolParam(description = "Markdown filename, must end with .md.") String filename,
            @ToolParam(description = "Knowledge domain. Allowed values: POLICY_FLOW or METRICS.") String domain,
            @ToolParam(description = "Markdown document content.") String content
    ) {
        return knowledgeIngestionService.ingest(new IngestRequest(
                filename,
                KnowledgeDomain.valueOf(domain.trim().toUpperCase()),
                content
        ));
    }

    @Tool(name = "service_health", description = "Return service health and MCP transport metadata.")
    public McpHealthResponse serviceHealth() {
        return new McpHealthResponse("ok", "finance-agent-service", "streamable-http", "/mcp");
    }

    public record McpHealthResponse(
            String status,
            String serviceName,
            String transport,
            String endpoint
    ) {
    }
}
