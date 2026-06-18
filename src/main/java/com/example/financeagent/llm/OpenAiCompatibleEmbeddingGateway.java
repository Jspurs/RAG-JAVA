package com.example.financeagent.llm;

import com.example.financeagent.config.FinanceAgentProperties;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import dev.langchain4j.model.output.Response;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class OpenAiCompatibleEmbeddingGateway implements EmbeddingGateway {

    private final FinanceAgentProperties properties;
    private final OpenAiEmbeddingModel model;

    public OpenAiCompatibleEmbeddingGateway(FinanceAgentProperties properties) {
        this.properties = properties;
        this.model = OpenAiEmbeddingModel.builder()
                .baseUrl(properties.getLlmBaseUrl())
                .apiKey(properties.getLlmApiKey())
                .modelName(properties.getLlmEmbeddingModel())
                .dimensions(properties.getLlmEmbeddingDimensions())
                .timeout(Duration.ofSeconds(60))
                .maxRetries(2)
                .build();
    }

    @Override
    public List<List<Double>> embedTexts(List<String> texts) {
        List<List<Double>> vectors = new ArrayList<List<Double>>();
        int batchSize = properties.getLlmEmbeddingBatchSize();
        for (int start = 0; start < texts.size(); start += batchSize) {
            int end = Math.min(start + batchSize, texts.size());
            List<TextSegment> segments = new ArrayList<TextSegment>(end - start);
            for (int index = start; index < end; index++) {
                segments.add(TextSegment.from(texts.get(index)));
            }
            Response<List<Embedding>> response = model.embedAll(segments);
            for (Embedding embedding : response.content()) {
                float[] raw = embedding.vector();
                List<Double> values = new ArrayList<Double>(raw.length);
                for (float value : raw) {
                    values.add((double) value);
                }
                vectors.add(values);
            }
        }
        return vectors;
    }
}
