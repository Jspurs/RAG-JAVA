package com.example.financeagent;

import com.example.financeagent.config.FinanceAgentProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class McpStreamableHttpIntegrationTest {

    private static final Path DOC_ROOT = Path.of("doc", "知识库样例");

    @LocalServerPort
    private int port;

    @Autowired
    private FinanceAgentProperties properties;

    @Autowired
    private ObjectMapper objectMapper;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @DynamicPropertySource
    static void configureExternalDependencies(DynamicPropertyRegistry registry) {
        QdrantPortForwardSupport.ensureStarted();
        QdrantPortForwardSupport.register(registry);
    }

    @BeforeAll
    void assertExternalDependenciesConfigured() {
        assertHasText(properties.getLlmBaseUrl());
        assertHasText(properties.getLlmApiKey());
        assertHasText(properties.getQdrantUrl());
    }

    @Test
    void toolListAndHealthAreAvailableOverStreamableHttp() throws Exception {
        McpSession session = initializeSession();

        JsonNode toolList = postMcp(session, request("tools/list", 2, Map.of()));
        Set<String> toolNames = new TreeSet<String>();
        for (JsonNode tool : toolList.path("result").path("tools")) {
            toolNames.add(tool.path("name").asText());
        }

        assertEquals(Set.of("finance_chat", "knowledge_ingest_markdown", "service_health"), toolNames);

        JsonNode healthCall = postMcp(session, request("tools/call", 3, Map.of(
                "name", "service_health",
                "arguments", Map.of()
        )));

        JsonNode healthResult = readToolPayload(healthCall);
        assertEquals("ok", healthResult.path("status").asText());
        assertEquals("streamable-http", healthResult.path("transport").asText());
        assertEquals("/mcp", healthResult.path("endpoint").asText());
    }

    @Test
    void financeChatToolUsesRealModelAndKnowledgeBase() throws Exception {
        McpSession session = initializeSession();

        ingestMarkdown(session, "01_差旅制度.md", "POLICY_FLOW");
        ingestMarkdown(session, "02_费用报销流程.md", "POLICY_FLOW");
        ingestMarkdown(session, "03_财务指标定义.md", "METRICS");

        JsonNode call = postMcp(session, request("tools/call", 10, Map.of(
                "name", "finance_chat",
                "arguments", Map.of(
                        "query", "营业收入 100 万，营业成本 62 万，毛利率是多少？",
                        "threadId", "mcp-thread-it-1"
                )
        )));

        JsonNode result = readToolPayload(call);
        assertEquals("METRIC", result.path("intent").asText());
        assertEquals("CALCULATE", result.path("metricAction").asText());
        assertTrue(result.path("answer").asText().contains("38.00%"));
        assertHasText(result.path("traceId").asText());
        assertHasText(result.path("threadId").asText());
        assertFalse(result.path("refused").asBoolean());
    }

    private void ingestMarkdown(McpSession session, String filename, String domain) throws Exception {
        JsonNode call = postMcp(session, request("tools/call", nextRequestId(), Map.of(
                "name", "knowledge_ingest_markdown",
                "arguments", Map.of(
                        "filename", filename,
                        "domain", domain,
                        "content", Files.readString(DOC_ROOT.resolve(filename), StandardCharsets.UTF_8)
                )
        )));

        JsonNode result = readToolPayload(call);
        assertEquals("indexed", result.path("status").asText(), result.toPrettyString());
        assertTrue(result.path("chunkCount").asInt() > 0, result.toPrettyString());
        assertEquals(domain, result.path("domain").asText());
    }

    private McpSession initializeSession() throws Exception {
        JsonNode initialize = postRawMcp(
                null,
                request("initialize", 1, Map.of(
                        "protocolVersion", "2025-03-26",
                        "capabilities", Map.of(),
                        "clientInfo", Map.of(
                                "name", "finance-agent-service-test",
                                "version", "1.0"
                        )
                ))
        ).body;

        String sessionId = lastSessionId;
        assertHasText(sessionId);
        assertEquals("finance-agent-service", initialize.path("result").path("serverInfo").path("name").asText());

        HttpResponse<String> notificationResponse = sendMcp(
                sessionId,
                objectMapper.writeValueAsString(Map.of(
                        "jsonrpc", "2.0",
                        "method", "notifications/initialized",
                        "params", Map.of()
                ))
        );
        assertEquals(202, notificationResponse.statusCode());
        return new McpSession(sessionId);
    }

    private long requestCounter = 100;
    private String lastSessionId;

    private synchronized long nextRequestId() {
        return requestCounter++;
    }

    private JsonNode postMcp(McpSession session, Map<String, Object> payload) throws Exception {
        return postRawMcp(session.sessionId(), payload).body;
    }

    private McpResponse postRawMcp(String sessionId, Map<String, Object> payload) throws Exception {
        HttpResponse<String> response = sendMcp(sessionId, objectMapper.writeValueAsString(payload));
        assertTrue(response.statusCode() >= 200 && response.statusCode() < 300, response.body());

        if (response.headers().firstValue("Mcp-Session-Id").isPresent()) {
            lastSessionId = response.headers().firstValue("Mcp-Session-Id").orElse("");
        }

        String body = response.body();
        String json = extractJsonRpcPayload(body);
        return new McpResponse(response, objectMapper.readTree(json));
    }

    private HttpResponse<String> sendMcp(String sessionId, String jsonBody) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl() + "/mcp"))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json, text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8));

        if (sessionId != null && !sessionId.isBlank()) {
            builder.header("Mcp-Session-Id", sessionId);
        }

        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private JsonNode readToolPayload(JsonNode response) throws Exception {
        assertFalse(response.path("result").path("isError").asBoolean(), response.toPrettyString());
        JsonNode content = response.path("result").path("content");
        assertTrue(content.isArray() && content.size() > 0, response.toPrettyString());
        String text = content.get(0).path("text").asText();
        assertHasText(text);
        return objectMapper.readTree(text);
    }

    private String extractJsonRpcPayload(String body) {
        if (body == null) {
            return "";
        }

        String trimmed = body.trim();
        if (trimmed.startsWith("{")) {
            return trimmed;
        }

        String[] lines = body.split("\\R");
        StringBuilder data = new StringBuilder();
        for (String line : lines) {
            if (line.startsWith("data:")) {
                data.append(line.substring(5).trim());
            }
        }
        return data.toString();
    }

    private Map<String, Object> request(String method, long id, Map<String, Object> params) {
        Map<String, Object> payload = new HashMap<String, Object>();
        payload.put("jsonrpc", "2.0");
        payload.put("id", id);
        payload.put("method", method);
        payload.put("params", params);
        return payload;
    }

    private String baseUrl() {
        return "http://127.0.0.1:" + port;
    }

    private void assertHasText(String value) {
        assertTrue(value != null && !value.trim().isEmpty());
    }

    private record McpSession(String sessionId) {
    }

    private record McpResponse(HttpResponse<String> httpResponse, JsonNode body) {
    }
}
