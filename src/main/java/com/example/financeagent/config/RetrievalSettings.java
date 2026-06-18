package com.example.financeagent.config;

public class RetrievalSettings {

    private final int topK;
    private final double keywordWeight;
    private final double vectorWeight;

    public RetrievalSettings(int topK, double keywordWeight, double vectorWeight) {
        this.topK = topK;
        this.keywordWeight = keywordWeight;
        this.vectorWeight = vectorWeight;
    }

    public int getTopK() {
        return topK;
    }

    public double getKeywordWeight() {
        return keywordWeight;
    }

    public double getVectorWeight() {
        return vectorWeight;
    }
}
