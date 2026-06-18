package com.example.financeagent.runtime;

import com.example.financeagent.domain.IntentType;
import com.example.financeagent.domain.MetricActionType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ModelClassificationParser {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final Pattern JSON_PATTERN = Pattern.compile("\\{.*}", Pattern.DOTALL);

    private ModelClassificationParser() {
    }

    public static IntentType parseIntent(String rawText) {
        JsonNode node = parseJson(rawText);
        String value = node.path("intent").asText("");
        if ("policy_flow".equals(value)) {
            return IntentType.POLICY_FLOW;
        }
        if ("metric".equals(value)) {
            return IntentType.METRIC;
        }
        if ("fallback".equals(value)) {
            return IntentType.FALLBACK;
        }
        throw new IllegalArgumentException("Invalid intent output: " + value);
    }

    public static MetricActionType parseMetricAction(String rawText) {
        JsonNode node = parseJson(rawText);
        String value = node.path("metric_action").asText("");
        if ("explain".equals(value)) {
            return MetricActionType.EXPLAIN;
        }
        if ("calculate".equals(value)) {
            return MetricActionType.CALCULATE;
        }
        throw new IllegalArgumentException("Invalid metric action output: " + value);
    }

    private static JsonNode parseJson(String rawText) {
        String trimmed = rawText.trim();
        try {
            return OBJECT_MAPPER.readTree(trimmed);
        } catch (IOException ignored) {
            Matcher matcher = JSON_PATTERN.matcher(trimmed);
            if (!matcher.find()) {
                throw new IllegalArgumentException("No JSON object found in model output");
            }
            try {
                return OBJECT_MAPPER.readTree(matcher.group());
            } catch (IOException exception) {
                throw new IllegalArgumentException(exception);
            }
        }
    }
}
