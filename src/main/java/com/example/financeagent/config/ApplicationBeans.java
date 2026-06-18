package com.example.financeagent.config;

import com.example.financeagent.ingestion.InMemoryKnowledgeRepository;
import com.example.financeagent.ingestion.KnowledgeIngestionService;
import com.example.financeagent.ingestion.KnowledgeRepository;
import com.example.financeagent.ingestion.KnowledgeVectorStore;
import com.example.financeagent.ingestion.QdrantKnowledgeVectorStore;
import com.example.financeagent.ingestion.StructuredChunker;
import com.example.financeagent.llm.ChatModelGateway;
import com.example.financeagent.llm.EmbeddingGateway;
import com.example.financeagent.llm.NoOpRerankGateway;
import com.example.financeagent.llm.OpenAiCompatibleChatModelGateway;
import com.example.financeagent.llm.OpenAiCompatibleEmbeddingGateway;
import com.example.financeagent.llm.RerankGateway;
import com.example.financeagent.runtime.FinanceAgentService;
import com.example.financeagent.runtime.InMemorySessionStore;
import com.example.financeagent.runtime.MetricCalculatorTool;
import com.example.financeagent.runtime.PromptBuilder;
import com.example.financeagent.runtime.SessionStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApplicationBeans {

    @Bean
    public StructuredChunker structuredChunker() {
        return new StructuredChunker();
    }

    @Bean
    public KnowledgeRepository knowledgeRepository() {
        return new InMemoryKnowledgeRepository();
    }

    @Bean
    public KnowledgeVectorStore knowledgeVectorStore(FinanceAgentProperties properties) {
        return new QdrantKnowledgeVectorStore(properties);
    }

    @Bean
    public SessionStore sessionStore(FinanceAgentProperties properties) {
        return new InMemorySessionStore(properties.getSessionTtlSeconds(), properties.getSessionMaxMessages());
    }

    @Bean
    public MetricCalculatorTool metricCalculatorTool() {
        return new MetricCalculatorTool();
    }

    @Bean
    public PromptBuilder promptBuilder() {
        return new PromptBuilder();
    }

    @Bean
    public ChatModelGateway chatModelGateway(FinanceAgentProperties properties) {
        return new OpenAiCompatibleChatModelGateway(properties);
    }

    @Bean
    public EmbeddingGateway embeddingGateway(FinanceAgentProperties properties) {
        return new OpenAiCompatibleEmbeddingGateway(properties);
    }

    @Bean
    public RerankGateway rerankGateway() {
        return new NoOpRerankGateway();
    }

    @Bean
    public KnowledgeIngestionService knowledgeIngestionService(
            FinanceAgentProperties properties,
            KnowledgeRepository knowledgeRepository,
            StructuredChunker structuredChunker,
            KnowledgeVectorStore knowledgeVectorStore,
            EmbeddingGateway embeddingGateway
    ) {
        return new KnowledgeIngestionService(
                properties,
                knowledgeRepository,
                structuredChunker,
                knowledgeVectorStore,
                embeddingGateway
        );
    }

    @Bean
    public FinanceAgentService financeAgentService(
            FinanceAgentProperties properties,
            KnowledgeVectorStore knowledgeVectorStore,
            SessionStore sessionStore,
            MetricCalculatorTool metricCalculatorTool,
            EmbeddingGateway embeddingGateway,
            RerankGateway rerankGateway,
            ChatModelGateway chatModelGateway,
            PromptBuilder promptBuilder
    ) {
        return new FinanceAgentService(
                properties,
                knowledgeVectorStore,
                sessionStore,
                metricCalculatorTool,
                embeddingGateway,
                rerankGateway,
                chatModelGateway,
                promptBuilder
        );
    }
}
