package com.example.financeagent.runtime;

public class MetricCalculationResult {

    private final String formulaName;
    private final double result;
    private final String expression;
    private final String explanation;

    public MetricCalculationResult(String formulaName, double result, String expression, String explanation) {
        this.formulaName = formulaName;
        this.result = result;
        this.expression = expression;
        this.explanation = explanation;
    }

    public String getFormulaName() {
        return formulaName;
    }

    public double getResult() {
        return result;
    }

    public String getExpression() {
        return expression;
    }

    public String getExplanation() {
        return explanation;
    }
}
