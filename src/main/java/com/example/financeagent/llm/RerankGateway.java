package com.example.financeagent.llm;

import java.util.List;

public interface RerankGateway {

    List<Integer> rerank(String query, List<String> documents, int topK);
}
