package com.example.financeagent;

import com.example.financeagent.runtime.MetricCalculationException;
import com.example.financeagent.runtime.MetricCalculationResult;
import com.example.financeagent.runtime.MetricCalculatorTool;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MetricCalculatorToolTest {

    @Test
    void calculatesGrossMargin() {
        MetricCalculationResult result = new MetricCalculatorTool().calculate("营业收入 100 万，营业成本 62 万，毛利率是多少？");

        assertEquals("(100.0 - 62.0) / 100.0", result.getExpression());
        assertEquals(0.38, result.getResult(), 0.0001);
    }

    @Test
    void rejectsInsufficientVariables() {
        assertThrows(MetricCalculationException.class, () ->
                new MetricCalculatorTool().calculate("请计算毛利率"));
    }
}
