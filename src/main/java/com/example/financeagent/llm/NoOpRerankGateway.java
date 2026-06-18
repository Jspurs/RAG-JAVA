package com.example.financeagent.llm;

import java.util.ArrayList;
import java.util.List;

public class NoOpRerankGateway implements RerankGateway {

    @Override
    public List<Integer> rerank(String query, List<String> documents, int topK) {
        List<Integer> indexes = new ArrayList<Integer>();
        for (int index = 0; index < Math.min(topK, documents.size()); index++) {
            indexes.add(index);
        }
        return indexes;
    }
}
