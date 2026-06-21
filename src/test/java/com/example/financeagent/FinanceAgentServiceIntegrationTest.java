package com.example.financeagent;

import com.example.financeagent.config.FinanceAgentProperties;
import com.example.financeagent.domain.ChatRequest;
import com.example.financeagent.domain.ChatResponse;
import com.example.financeagent.domain.IngestRequest;
import com.example.financeagent.domain.IngestResponse;
import com.example.financeagent.domain.IntentType;
import com.example.financeagent.domain.KnowledgeDomain;
import com.example.financeagent.domain.MetricActionType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class FinanceAgentServiceIntegrationTest {

    private static final Path DOC_ROOT = Path.of("doc", "知识库样例");

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private FinanceAgentProperties properties;

    @DynamicPropertySource
    static void configureExternalDependencies(DynamicPropertyRegistry registry) {
        QdrantPortForwardSupport.ensureStarted();
        QdrantPortForwardSupport.register(registry);
    }

    @BeforeAll
    void prepareKnowledgeBase() throws IOException {
        assertHasText(properties.getLlmBaseUrl());
        assertHasText(properties.getLlmApiKey());
        assertHasText(properties.getQdrantUrl());

        ingest("01_差旅制度.md", KnowledgeDomain.POLICY_FLOW);
        ingest("02_费用报销流程.md", KnowledgeDomain.POLICY_FLOW);
        ingest("03_财务指标定义.md", KnowledgeDomain.METRICS);
    }

    @Test
    void healthEndpointIsAvailable() {
        Map<?, ?> response = restTemplate.getForObject(baseUrl() + "/healthz", Map.class);

        assertNotNull(response);
        assertEquals("ok", response.get("status"));
    }

    @Test
    void policyQaReturnsAnswerFromRealService() {
        ChatResponse response = chat(new ChatRequest("上海出差，主管级员工住宿标准是多少？", null));

        assertEquals(IntentType.POLICY_FLOW, response.getIntent());
        assertFalse(response.getCitations().isEmpty());
        assertTrue(response.getAnswer().contains("450") || response.getAnswer().contains("四百五"));
        assertFalse(response.isRefused());
    }

    @Test
    void metricCalculationUsesRealModelAndKnowledgeBase() {
        ChatResponse response = chat(new ChatRequest("营业收入 100 万，营业成本 62 万，毛利率是多少？", null));

        assertEquals(IntentType.METRIC, response.getIntent());
        assertEquals(MetricActionType.CALCULATE, response.getMetricAction());
        assertTrue(response.getAnswer().contains("38.00%"));
    }

    @Test
    void metricExplanationReturnsCitation() {
        ChatResponse response = chat(new ChatRequest("毛利率是什么意思？", null));

        assertEquals(IntentType.METRIC, response.getIntent());
        assertEquals(MetricActionType.EXPLAIN, response.getMetricAction());
        assertFalse(response.getCitations().isEmpty());
        assertHasText(response.getAnswer());
    }

    @Test
    void ambiguousQuestionRequiresClarification() {
        ChatResponse response = chat(new ChatRequest("这个报销怎么办？", null));

        assertEquals(IntentType.POLICY_FLOW, response.getIntent());
        assertTrue(response.isNeedsClarification());
        assertNotNull(response.getClarification());
        assertHasText(response.getAnswer());
    }

    @Test
    void outOfScopeQuestionIsRejected() {
        ChatResponse response = chat(new ChatRequest("企业所得税税率是多少？", null));

        assertTrue(response.isRefused());
        assertTrue(response.isNeedsClarification());
        assertHasText(response.getRefusalReason());
    }

    @Test
    void followUpUsesThreadContext() {
        ChatResponse first = chat(new ChatRequest("上海出差，主管级员工住宿标准是多少？", "thread-it-1"));
        ChatResponse second = chat(new ChatRequest("那如果超标了怎么办？", "thread-it-1"));

        assertEquals(IntentType.POLICY_FLOW, first.getIntent());
        assertEquals(IntentType.POLICY_FLOW, second.getIntent());
        assertTrue(second.getAnswer().contains("超标") || second.getAnswer().contains("个人承担") || second.getAnswer().contains("说明"));
    }

    private void ingest(String filename, KnowledgeDomain domain) throws IOException {
        IngestRequest request = new IngestRequest(
                filename,
                domain,
                Files.readString(DOC_ROOT.resolve(filename), StandardCharsets.UTF_8)
        );
        IngestResponse response = restTemplate.postForObject(baseUrl() + "/v1/knowledge/ingest", request, IngestResponse.class);

        assertNotNull(response);
        assertEquals("indexed", response.getStatus(), response.getMessage());
        assertTrue(response.getChunkCount() > 0);
    }

    private ChatResponse chat(ChatRequest request) {
        ChatResponse response = restTemplate.postForObject(baseUrl() + "/v1/chat", request, ChatResponse.class);
        assertNotNull(response);
        assertHasText(response.getTraceId());
        assertHasText(response.getThreadId());
        assertHasText(response.getAnswer());
        return response;
    }

    private String baseUrl() {
        return "http://127.0.0.1:" + port;
    }

    private void assertHasText(String value) {
        assertTrue(value != null && !value.trim().isEmpty());
    }
}
