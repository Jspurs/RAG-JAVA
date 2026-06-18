package com.example.financeagent.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class ApplicationStartupLogger {

    private static final Logger log = LoggerFactory.getLogger(ApplicationStartupLogger.class);

    private final FinanceAgentProperties properties;

    public ApplicationStartupLogger(FinanceAgentProperties properties) {
        this.properties = properties;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void logStartupSummary() {
        log.info(
                "Finance agent ready: llmBaseUrl={}, chatModel={}, embeddingModel={}, rerankEnabled={}, qdrantUrl={}, policyCollection={}, metricCollection={}, sessionTtlSeconds={}, sessionMaxMessages={}",
                properties.getLlmBaseUrl(),
                properties.getLlmChatModel(),
                properties.getLlmEmbeddingModel(),
                properties.isEnableRerank(),
                properties.getQdrantUrl(),
                properties.getQdrantPolicyCollection(),
                properties.getQdrantMetricCollection(),
                properties.getSessionTtlSeconds(),
                properties.getSessionMaxMessages()
        );
    }
}
