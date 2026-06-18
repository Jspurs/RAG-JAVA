package com.example.financeagent.runtime;

import com.example.financeagent.domain.IntentType;
import com.example.financeagent.domain.MetricActionType;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

public final class RuleIntentClassifier {

    private static final List<String> METRIC_KEYWORDS = Arrays.asList("毛利率", "预算执行率", "指标", "公式", "收入", "成本");
    private static final List<String> POLICY_KEYWORDS = Arrays.asList("报销", "差旅", "出差", "审批", "住宿", "机票", "流程", "发票", "票据");

    private RuleIntentClassifier() {
    }

    public static IntentType classifyIntent(String query) {
        for (String keyword : METRIC_KEYWORDS) {
            if (query.contains(keyword)) {
                return IntentType.METRIC;
            }
        }
        for (String keyword : POLICY_KEYWORDS) {
            if (query.contains(keyword)) {
                return IntentType.POLICY_FLOW;
            }
        }
        return IntentType.FALLBACK;
    }

    public static MetricActionType classifyMetricAction(String query) {
        return Pattern.compile("\\d").matcher(query).find()
                ? MetricActionType.CALCULATE
                : MetricActionType.EXPLAIN;
    }
}
