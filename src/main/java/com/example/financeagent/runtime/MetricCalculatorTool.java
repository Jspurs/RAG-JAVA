package com.example.financeagent.runtime;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MetricCalculatorTool {

    private static final Pattern NUMBER_PATTERN = Pattern.compile("(\\d+(?:\\.\\d+)?)");

    public MetricCalculationResult calculate(String query) {
        if (query.contains("毛利率")) {
            return calculateGrossMargin(query);
        }
        throw new MetricCalculationException("当前仅实现了毛利率示例计算，请补充更多指标公式实现。");
    }

    private MetricCalculationResult calculateGrossMargin(String query) {
        Matcher matcher = NUMBER_PATTERN.matcher(query);
        List<Double> numbers = new ArrayList<Double>();
        while (matcher.find()) {
            numbers.add(Double.parseDouble(matcher.group(1)));
        }
        if (numbers.size() < 2) {
            throw new MetricCalculationException("计算毛利率至少需要收入和成本两个数值。");
        }
        double revenue = numbers.get(0);
        double cost = numbers.get(1);
        if (revenue == 0.0) {
            throw new MetricCalculationException("收入不能为 0。");
        }
        double result = (revenue - cost) / revenue;
        return new MetricCalculationResult(
                "毛利率",
                result,
                "(" + revenue + " - " + cost + ") / " + revenue,
                "毛利率 = (营业收入 - 营业成本) / 营业收入"
        );
    }
}
