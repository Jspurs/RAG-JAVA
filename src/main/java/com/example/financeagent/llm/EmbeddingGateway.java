package com.example.financeagent.llm;

import java.util.List;

public interface EmbeddingGateway {

    List<List<Double>> embedTexts(List<String> texts);
}
