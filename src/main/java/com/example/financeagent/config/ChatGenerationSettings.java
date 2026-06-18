package com.example.financeagent.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ChatGenerationSettings {

    private final double temperature;
    private final int maxTokens;
    private final double topP;
    private final double presencePenalty;
    private final List<String> stopSequences;

    public ChatGenerationSettings(
            double temperature,
            int maxTokens,
            double topP,
            double presencePenalty,
            List<String> stopSequences
    ) {
        this.temperature = temperature;
        this.maxTokens = maxTokens;
        this.topP = topP;
        this.presencePenalty = presencePenalty;
        this.stopSequences = Collections.unmodifiableList(new ArrayList<String>(stopSequences));
    }

    public double getTemperature() {
        return temperature;
    }

    public int getMaxTokens() {
        return maxTokens;
    }

    public double getTopP() {
        return topP;
    }

    public double getPresencePenalty() {
        return presencePenalty;
    }

    public List<String> getStopSequences() {
        return stopSequences;
    }
}
