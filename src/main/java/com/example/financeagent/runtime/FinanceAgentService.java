package com.example.financeagent.runtime;

import com.example.financeagent.config.ChatGenerationSettings;
import com.example.financeagent.config.FinanceAgentProperties;
import com.example.financeagent.config.RetrievalSettings;
import com.example.financeagent.domain.ChatRequest;
import com.example.financeagent.domain.ChatResponse;
import com.example.financeagent.domain.Citation;
import com.example.financeagent.domain.ClarificationRequest;
import com.example.financeagent.domain.IntentType;
import com.example.financeagent.domain.KnowledgeDomain;
import com.example.financeagent.domain.MetricActionType;
import com.example.financeagent.domain.RetrievedChunk;
import com.example.financeagent.ingestion.KnowledgeVectorStore;
import com.example.financeagent.llm.ChatModelGateway;
import com.example.financeagent.llm.EmbeddingGateway;
import com.example.financeagent.llm.RerankGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class FinanceAgentService {

    private static final DecimalFormat PERCENT = new DecimalFormat("0.00%");
    private static final Logger log = LoggerFactory.getLogger(FinanceAgentService.class);

    private final FinanceAgentProperties properties;
    private final KnowledgeVectorStore vectorStore;
    private final SessionStore sessionStore;
    private final MetricCalculatorTool metricTool;
    private final EmbeddingGateway embeddingGateway;
    private final RerankGateway rerankGateway;
    private final ChatModelGateway chatModelGateway;
    private final PromptBuilder promptBuilder;

    public FinanceAgentService(
            FinanceAgentProperties properties,
            KnowledgeVectorStore vectorStore,
            SessionStore sessionStore,
            MetricCalculatorTool metricTool,
            EmbeddingGateway embeddingGateway,
            RerankGateway rerankGateway,
            ChatModelGateway chatModelGateway,
            PromptBuilder promptBuilder
    ) {
        this.properties = properties;
        this.vectorStore = vectorStore;
        this.sessionStore = sessionStore;
        this.metricTool = metricTool;
        this.embeddingGateway = embeddingGateway;
        this.rerankGateway = rerankGateway;
        this.chatModelGateway = chatModelGateway;
        this.promptBuilder = promptBuilder;
    }

    public ChatResponse chat(ChatRequest request) {
        String threadId = request.getThreadId() == null || request.getThreadId().trim().isEmpty()
                ? UUID.randomUUID().toString().replace("-", "")
                : request.getThreadId();
        String traceId = UUID.randomUUID().toString().replace("-", "");
        log.info("Starting chat flow: traceId={}, threadId={}", traceId, threadId);
        List<SessionMessage> history = sessionStore.getMessages(threadId);
        String effectiveQuery = expandWithContext(request.getQuery(), history);
        IntentType intent = routeIntent(effectiveQuery, history);
        log.info("Routed chat intent: traceId={}, threadId={}, intent={}", traceId, threadId, intent);
        sessionStore.append(threadId, "user", request.getQuery());

        if (intent == IntentType.FALLBACK) {
            log.info("Returning fallback response: traceId={}, threadId={}", traceId, threadId);
            return fallbackResponse(threadId, traceId);
        }

        if (intent == IntentType.POLICY_FLOW) {
            if (needsPolicyClarification(effectiveQuery)) {
                return clarificationResponse(threadId, traceId, intent, effectiveQuery, history);
            }
            List<RetrievedChunk> hits = search(
                    KnowledgeDomain.POLICY_FLOW,
                    effectiveQuery,
                    properties.getPolicyRetrieval()
            );
            log.info("Policy retrieval completed: traceId={}, threadId={}, hits={}", traceId, threadId, hits.size());
            if (hits.isEmpty()) {
                log.info("Policy retrieval returned no hits: traceId={}, threadId={}", traceId, threadId);
                return refusalResponse(threadId, traceId, intent, null);
            }
            String answer = generatePolicyAnswer(effectiveQuery, hits, history);
            ChatResponse response = baseResponse(threadId, traceId, intent);
            response.setAnswer(answer);
            response.setCitations(citationsFromHits(hits));
            sessionStore.append(threadId, "assistant", answer);
            return response;
        }

        MetricActionType metricAction = routeMetricAction(effectiveQuery, history);
        log.info("Routed metric action: traceId={}, threadId={}, action={}", traceId, threadId, metricAction);
        List<RetrievedChunk> hits = search(
                KnowledgeDomain.METRICS,
                effectiveQuery,
                properties.getMetricRetrieval()
        );
        log.info("Metric retrieval completed: traceId={}, threadId={}, hits={}", traceId, threadId, hits.size());
        if (metricAction == MetricActionType.EXPLAIN) {
            if (hits.isEmpty()) {
                log.info("Metric explanation retrieval returned no hits: traceId={}, threadId={}", traceId, threadId);
                return refusalResponse(threadId, traceId, intent, metricAction);
            }
            String answer = generateMetricExplanation(effectiveQuery, hits, history);
            ChatResponse response = baseResponse(threadId, traceId, intent);
            response.setMetricAction(metricAction);
            response.setAnswer(answer);
            response.setCitations(citationsFromHits(hits));
            sessionStore.append(threadId, "assistant", answer);
            return response;
        }

        try {
            MetricCalculationResult result = metricTool.calculate(effectiveQuery);
            log.info("Metric calculation succeeded: traceId={}, threadId={}, action={}, result={}", traceId, threadId, metricAction, result.getResult());
            ChatResponse response = baseResponse(threadId, traceId, intent);
            response.setMetricAction(metricAction);
            response.setAnswer(
                    result.getExplanation()
                            + "\n计算表达式：" + result.getExpression()
                            + "\n计算结果：" + PERCENT.format(result.getResult())
            );
            response.setCitations(citationsFromHits(hits));
            sessionStore.append(threadId, "assistant", response.getAnswer());
            return response;
        } catch (MetricCalculationException exception) {
            log.warn("Metric calculation failed: traceId={}, threadId={}, action={}, message={}", traceId, threadId, metricAction, exception.getMessage());
            ChatResponse response = baseResponse(threadId, traceId, intent);
            response.setMetricAction(metricAction);
            response.setAnswer(exception.getMessage());
            response.setNeedsClarification(true);
            response.setClarification(new ClarificationRequest("指标计算缺少必要变量", Collections.singletonList("完整变量值")));
            sessionStore.append(threadId, "assistant", response.getAnswer());
            return response;
        }
    }

    private ChatResponse baseResponse(String threadId, String traceId, IntentType intent) {
        ChatResponse response = new ChatResponse();
        response.setThreadId(threadId);
        response.setTraceId(traceId);
        response.setIntent(intent);
        return response;
    }

    private ChatResponse fallbackResponse(String threadId, String traceId) {
        ChatResponse response = baseResponse(threadId, traceId, IntentType.FALLBACK);
        response.setAnswer("当前知识库仅覆盖差旅制度、费用报销流程和财务指标定义，请补充更具体的财务问题。");
        response.setNeedsClarification(true);
        response.setRefused(true);
        response.setRefusalReason("知识库范围不足或缺少必要条件");
        response.setClarification(new ClarificationRequest("问题不在当前知识域或缺少必要条件", Collections.singletonList("费用类型或指标名称")));
        sessionStore.append(threadId, "assistant", response.getAnswer());
        return response;
    }

    private ChatResponse clarificationResponse(
            String threadId,
            String traceId,
            IntentType intent,
            String query,
            List<SessionMessage> history
    ) {
        String answer;
        try {
            PromptMessages prompt = promptBuilder.buildPolicyClarificationPrompt(query, history);
            answer = chatModelGateway.generate(prompt.getSystem(), prompt.getUser(), routingSettings());
        } catch (RuntimeException exception) {
            answer = "请补充费用类型、出差城市、员工级别、金额区间或当前所在流程节点。";
        }
        ChatResponse response = baseResponse(threadId, traceId, intent);
        response.setAnswer(answer);
        response.setNeedsClarification(true);
        response.setClarification(new ClarificationRequest(
                "制度问题缺少关键条件",
                Arrays.asList("费用类型", "出差城市", "员工级别", "金额区间", "流程节点")
        ));
        sessionStore.append(threadId, "assistant", answer);
        return response;
    }

    private ChatResponse refusalResponse(String threadId, String traceId, IntentType intent, MetricActionType metricAction) {
        ChatResponse response = baseResponse(threadId, traceId, intent);
        response.setMetricAction(metricAction);
        response.setAnswer("当前知识库中没有检索到足够依据，建议补充更具体条件或补充知识文档。");
        response.setNeedsClarification(true);
        response.setRefused(true);
        response.setRefusalReason("未检索到足够知识依据");
        response.setClarification(new ClarificationRequest("检索结果不足以形成可靠回答", Collections.singletonList("更具体的问题条件")));
        sessionStore.append(threadId, "assistant", response.getAnswer());
        return response;
    }

    private IntentType routeIntent(String query, List<SessionMessage> history) {
        IntentType ruleIntent = RuleIntentClassifier.classifyIntent(query);
        if (ruleIntent == IntentType.FALLBACK && history.isEmpty()) {
            return IntentType.FALLBACK;
        }
        try {
            PromptMessages prompt = promptBuilder.buildIntentRouterPrompt(query, history);
            String raw = chatModelGateway.generate(prompt.getSystem(), prompt.getUser(), routingSettings());
            IntentType modelIntent = ModelClassificationParser.parseIntent(raw);
            if (ruleIntent != IntentType.FALLBACK && modelIntent != ruleIntent) {
                return ruleIntent;
            }
            if (modelIntent == IntentType.FALLBACK && ruleIntent != IntentType.FALLBACK) {
                return ruleIntent;
            }
            return modelIntent;
        } catch (RuntimeException exception) {
            log.warn("Intent routing fell back to rule-based classifier: {}", exception.getMessage());
            return ruleIntent;
        }
    }

    private MetricActionType routeMetricAction(String query, List<SessionMessage> history) {
        MetricActionType ruleAction = RuleIntentClassifier.classifyMetricAction(query);
        try {
            PromptMessages prompt = promptBuilder.buildMetricActionPrompt(query, history);
            String raw = chatModelGateway.generate(prompt.getSystem(), prompt.getUser(), routingSettings());
            MetricActionType modelAction = ModelClassificationParser.parseMetricAction(raw);
            if (modelAction != ruleAction && ruleAction == MetricActionType.CALCULATE) {
                return ruleAction;
            }
            return modelAction;
        } catch (RuntimeException exception) {
            log.warn("Metric action routing fell back to rule-based classifier: {}", exception.getMessage());
            return ruleAction;
        }
    }

    private String generatePolicyAnswer(String query, List<RetrievedChunk> hits, List<SessionMessage> history) {
        PromptMessages prompt = promptBuilder.buildPolicyPrompt(query, hits, history);
        return generateWithFallback(prompt, properties.getPolicyChatGeneration(), buildPolicyFallback(hits));
    }

    private String generateMetricExplanation(String query, List<RetrievedChunk> hits, List<SessionMessage> history) {
        PromptMessages prompt = promptBuilder.buildMetricExplainPrompt(query, hits, history);
        return generateWithFallback(prompt, properties.getMetricChatGeneration(), buildMetricFallback(hits));
    }

    private String generateWithFallback(PromptMessages prompt, ChatGenerationSettings settings, String fallback) {
        try {
            return chatModelGateway.generate(prompt.getSystem(), prompt.getUser(), settings);
        } catch (RuntimeException exception) {
            log.warn("Chat generation failed, using fallback answer: {}", exception.getMessage());
            return fallback;
        }
    }

    private ChatGenerationSettings routingSettings() {
        return new ChatGenerationSettings(0.0, 64, 0.1, 0.0, Collections.<String>emptyList());
    }

    private List<RetrievedChunk> search(KnowledgeDomain domain, String query, RetrievalSettings retrievalSettings) {
        List<Double> queryVector = embeddingGateway.embedTexts(Collections.singletonList(query)).get(0);
        List<RetrievedChunk> candidates = vectorStore.search(domain, queryVector, Math.max(retrievalSettings.getTopK() * 3, retrievalSettings.getTopK()));
        log.debug("Vector search returned candidates: domain={}, requestedTopK={}, candidates={}", domain, retrievalSettings.getTopK(), candidates.size());
        List<String> terms = tokenize(query);
        List<RetrievedChunk> scored = new ArrayList<RetrievedChunk>();
        for (RetrievedChunk candidate : candidates) {
            double keywordScore = keywordScore(terms, candidate);
            double finalScore = retrievalSettings.getVectorWeight() * candidate.getVectorScore()
                    + retrievalSettings.getKeywordWeight() * keywordScore;
            scored.add(candidate.withScores(candidate.getVectorScore(), finalScore));
        }
        scored.sort((left, right) -> Double.compare(right.getFinalScore(), left.getFinalScore()));
        if (properties.isEnableRerank() && !scored.isEmpty()) {
            List<Integer> rerankedIndexes = rerankGateway.rerank(query, toTexts(scored), Math.min(retrievalSettings.getTopK(), scored.size()));
            if (!rerankedIndexes.isEmpty()) {
                List<RetrievedChunk> reranked = new ArrayList<RetrievedChunk>();
                for (Integer index : rerankedIndexes) {
                    if (index >= 0 && index < scored.size()) {
                        reranked.add(scored.get(index));
                    }
                }
                for (RetrievedChunk chunk : scored) {
                    if (!reranked.contains(chunk)) {
                        reranked.add(chunk);
                    }
                }
                scored = reranked;
            }
        }
        log.debug("Search ranking completed: domain={}, finalHits={}", domain, Math.min(retrievalSettings.getTopK(), scored.size()));
        return scored.subList(0, Math.min(retrievalSettings.getTopK(), scored.size()));
    }

    private List<String> toTexts(List<RetrievedChunk> chunks) {
        List<String> texts = new ArrayList<String>();
        for (RetrievedChunk chunk : chunks) {
            texts.add(chunk.getText());
        }
        return texts;
    }

    private double keywordScore(List<String> terms, RetrievedChunk chunk) {
        if (terms.isEmpty()) {
            return 0.0;
        }
        String haystack = chunk.getText() + " " + chunk.getCitationText() + " " + String.join(" ", chunk.getTitlePath()) + " " + String.join(" ", chunk.getKeywords());
        int matches = 0;
        for (String term : terms) {
            if (haystack.contains(term)) {
                matches++;
            }
        }
        return (double) matches / (double) terms.size();
    }

    private List<String> tokenize(String query) {
        String cleaned = query.replace("\n", " ")
                .replace("，", " ")
                .replace("。", " ")
                .replace("？", " ")
                .replace("！", " ");
        List<String> tokens = new ArrayList<String>();
        for (String part : cleaned.split("\\s+")) {
            if (part.length() >= 2) {
                tokens.add(part);
            }
        }
        return tokens;
    }

    private List<Citation> citationsFromHits(List<RetrievedChunk> hits) {
        List<Citation> citations = new ArrayList<Citation>();
        for (RetrievedChunk hit : hits) {
            citations.add(new Citation(hit.getDocumentId(), hit.getDocumentName(), hit.getTitlePath(), hit.getCitationText()));
        }
        return citations;
    }

    private String buildPolicyFallback(List<RetrievedChunk> hits) {
        RetrievedChunk primary = hits.get(0);
        String title = primary.getTitlePath().isEmpty() ? primary.getDocumentName() : String.join(" / ", primary.getTitlePath());
        return "根据《" + primary.getDocumentName() + "》中“" + title + "”相关内容：" + primary.getCitationText();
    }

    private String buildMetricFallback(List<RetrievedChunk> hits) {
        RetrievedChunk primary = hits.get(0);
        String title = primary.getTitlePath().isEmpty() ? primary.getDocumentName() : String.join(" / ", primary.getTitlePath());
        return "根据《" + primary.getDocumentName() + "》中“" + title + "”相关定义：" + primary.getCitationText();
    }

    private String expandWithContext(String query, List<SessionMessage> history) {
        List<String> followUpMarkers = Arrays.asList("那", "这个", "如果", "超标", "怎么办", "还需要", "然后呢");
        for (String marker : followUpMarkers) {
            if (query.contains(marker)) {
                for (int index = history.size() - 1; index >= 0; index--) {
                    SessionMessage message = history.get(index);
                    if ("user".equals(message.getRole())) {
                        return message.getContent() + "\n追问：" + query;
                    }
                }
            }
        }
        return query;
    }

    private boolean needsPolicyClarification(String query) {
        List<String> genericPatterns = Arrays.asList("怎么搞", "怎么办", "咋办", "如何处理");
        List<String> specificityTokens = Arrays.asList("住宿", "机票", "火车", "审批", "发票", "票据", "上海", "北京", "元", "级");
        boolean generic = false;
        for (String pattern : genericPatterns) {
            if (query.contains(pattern)) {
                generic = true;
                break;
            }
        }
        if (!generic) {
            return false;
        }
        for (String token : specificityTokens) {
            if (query.contains(token)) {
                return false;
            }
        }
        return true;
    }
}
