package com.example.financeagent.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class FinanceAgentPropertiesTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(TestConfiguration.class)
            .withPropertyValues(
                    "finance-agent.llm-base-url=https://example.com/v1",
                    "finance-agent.llm-api-key=test-key",
                    "finance-agent.chat-policy-stop-sequences=END||STOP",
                    "finance-agent.chat-metric-stop-sequences=FINAL"
            );

    @Test
    void bindsPropertiesAndParsesStopSequences() {
        contextRunner.run(context -> {
            FinanceAgentProperties properties = context.getBean(FinanceAgentProperties.class);
            assertNotNull(properties);
            assertEquals("https://example.com/v1", properties.getLlmBaseUrl());
            assertEquals("test-key", properties.getLlmApiKey());
            assertEquals(List.of("END", "STOP"), properties.getPolicyChatGeneration().getStopSequences());
            assertEquals(List.of("FINAL"), properties.getMetricChatGeneration().getStopSequences());
        });
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(FinanceAgentProperties.class)
    static class TestConfiguration {
    }
}
