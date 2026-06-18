package com.example.financeagent;

import com.example.financeagent.domain.IntentType;
import com.example.financeagent.domain.MetricActionType;
import com.example.financeagent.runtime.RuleIntentClassifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RuleIntentClassifierTest {

    @Test
    void classifiesMetricIntent() {
        assertEquals(IntentType.METRIC, RuleIntentClassifier.classifyIntent("我想了解毛利率定义"));
    }

    @Test
    void classifiesPolicyIntent() {
        assertEquals(IntentType.POLICY_FLOW, RuleIntentClassifier.classifyIntent("住宿报销流程怎么走"));
    }

    @Test
    void classifiesMetricAction() {
        assertEquals(MetricActionType.CALCULATE, RuleIntentClassifier.classifyMetricAction("收入 100，成本 62，毛利率多少"));
    }
}
