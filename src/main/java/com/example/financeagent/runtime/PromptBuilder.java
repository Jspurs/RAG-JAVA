package com.example.financeagent.runtime;

import com.example.financeagent.domain.RetrievedChunk;

import java.util.List;

public class PromptBuilder {

    public PromptMessages buildIntentRouterPrompt(String query, List<SessionMessage> history) {
        return new PromptMessages(
                "你是财务问答路由分类器。只返回 JSON，格式必须是 {\"intent\":\"policy_flow\"}、{\"intent\":\"metric\"} 或 {\"intent\":\"fallback\"}。",
                "最近会话：\n" + formatHistory(history) + "\n\n当前问题：\n" + query
        );
    }

    public PromptMessages buildMetricActionPrompt(String query, List<SessionMessage> history) {
        return new PromptMessages(
                "你是财务指标问题二级分类器。只返回 JSON，格式必须是 {\"metric_action\":\"explain\"} 或 {\"metric_action\":\"calculate\"}。",
                "最近会话：\n" + formatHistory(history) + "\n\n当前指标问题：\n" + query
        );
    }

    public PromptMessages buildPolicyPrompt(String query, List<RetrievedChunk> hits, List<SessionMessage> history) {
        return new PromptMessages(
                "你是制度问答助手。必须严格依据给定知识片段回答，不得编造制度、金额或外部政策。引用会由系统单独返回。",
                composeUserPrompt(query, hits, history, "请先给结论，再补充适用条件、流程要点或限制说明。")
        );
    }

    public PromptMessages buildMetricExplainPrompt(String query, List<RetrievedChunk> hits, List<SessionMessage> history) {
        return new PromptMessages(
                "你是指标解释助手。必须严格依据给定知识片段解释定义、公式和变量口径，不得自行编造计算结果。",
                composeUserPrompt(query, hits, history, "请优先解释定义、公式、变量含义和适用口径。")
        );
    }

    public PromptMessages buildPolicyClarificationPrompt(String query, List<SessionMessage> history) {
        return new PromptMessages(
                "你是财务问答澄清助手。请基于当前问题生成一条简洁中文澄清问题，提示用户补充必要条件，不要输出多余解释。",
                "最近会话：\n" + formatHistory(history) + "\n\n当前模糊问题：\n" + query
        );
    }

    private String composeUserPrompt(String query, List<RetrievedChunk> hits, List<SessionMessage> history, String instruction) {
        return "用户问题：\n" + query + "\n\n最近会话：\n" + formatHistory(history) + "\n\n知识片段：\n"
                + formatHits(hits) + "\n\n回答要求：\n" + instruction;
    }

    private String formatHistory(List<SessionMessage> history) {
        if (history.isEmpty()) {
            return "无";
        }
        StringBuilder builder = new StringBuilder();
        int start = Math.max(0, history.size() - 4);
        for (int index = start; index < history.size(); index++) {
            SessionMessage message = history.get(index);
            builder.append(message.getRole()).append(": ").append(message.getContent()).append("\n");
        }
        return builder.toString().trim();
    }

    private String formatHits(List<RetrievedChunk> hits) {
        StringBuilder builder = new StringBuilder();
        for (int index = 0; index < hits.size(); index++) {
            RetrievedChunk hit = hits.get(index);
            builder.append("[片段").append(index + 1).append("] 文档：").append(hit.getDocumentName()).append("\n");
            builder.append("标题：").append(String.join(" / ", hit.getTitlePath())).append("\n");
            builder.append("内容：").append(hit.getText()).append("\n\n");
        }
        return builder.toString().trim();
    }
}
