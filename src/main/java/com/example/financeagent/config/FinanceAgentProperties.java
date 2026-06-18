package com.example.financeagent.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@ConfigurationProperties(prefix = "finance-agent")
@Validated
public class FinanceAgentProperties {

    @NotBlank
    private String llmBaseUrl = "";
    @NotBlank
    private String llmApiKey = "";
    private String llmChatModel = "qwen3.5-flash";
    private String llmEmbeddingModel = "text-embedding-v4";
    private String llmRerankModel = "qwen3-rerank";
    private int llmEmbeddingDimensions = 1024;
    @Min(1)
    private int llmEmbeddingBatchSize = 10;
    private String qdrantUrl = "http://127.0.0.1:6333";
    private String qdrantApiKey = "";
    private int qdrantGrpcPort = 6334;
    private String qdrantPolicyCollection = "policy_flow";
    private String qdrantMetricCollection = "metrics";
    private boolean enableRerank = true;
    private String httpAuthMode = "disabled";
    @Min(1)
    private int sessionTtlSeconds = 3600;
    @Min(1)
    private int sessionMaxMessages = 6;
    private int chunkPolicyTargetSize = 500;
    private int chunkPolicyOverlap = 80;
    private int chunkPolicyTableMaxSize = 800;
    private int chunkMetricTargetSize = 450;
    private int chunkMetricOverlap = 60;
    private int chunkMetricTableMaxSize = 800;
    private int retrievalPolicyTopK = 4;
    private double retrievalPolicyKeywordWeight = 0.3;
    private double retrievalPolicyVectorWeight = 0.7;
    private int retrievalMetricTopK = 5;
    private double retrievalMetricKeywordWeight = 0.4;
    private double retrievalMetricVectorWeight = 0.6;
    private double chatPolicyTemperature = 0.2;
    private int chatPolicyMaxTokens = 600;
    private double chatPolicyTopP = 0.9;
    private double chatPolicyPresencePenalty = 0.0;
    private String chatPolicyStopSequences = "";
    private double chatMetricTemperature = 0.1;
    private int chatMetricMaxTokens = 500;
    private double chatMetricTopP = 0.8;
    private double chatMetricPresencePenalty = 0.0;
    private String chatMetricStopSequences = "";

    public ChunkingSettings getPolicyChunking() {
        return new ChunkingSettings(chunkPolicyTargetSize, chunkPolicyOverlap, chunkPolicyTableMaxSize);
    }

    public ChunkingSettings getMetricChunking() {
        return new ChunkingSettings(chunkMetricTargetSize, chunkMetricOverlap, chunkMetricTableMaxSize);
    }

    public RetrievalSettings getPolicyRetrieval() {
        return new RetrievalSettings(retrievalPolicyTopK, retrievalPolicyKeywordWeight, retrievalPolicyVectorWeight);
    }

    public RetrievalSettings getMetricRetrieval() {
        return new RetrievalSettings(retrievalMetricTopK, retrievalMetricKeywordWeight, retrievalMetricVectorWeight);
    }

    public ChatGenerationSettings getPolicyChatGeneration() {
        return new ChatGenerationSettings(
                chatPolicyTemperature,
                chatPolicyMaxTokens,
                chatPolicyTopP,
                chatPolicyPresencePenalty,
                parseStopSequences(chatPolicyStopSequences)
        );
    }

    public ChatGenerationSettings getMetricChatGeneration() {
        return new ChatGenerationSettings(
                chatMetricTemperature,
                chatMetricMaxTokens,
                chatMetricTopP,
                chatMetricPresencePenalty,
                parseStopSequences(chatMetricStopSequences)
        );
    }

    public List<String> parseStopSequences(String rawValue) {
        if (rawValue == null || rawValue.trim().isEmpty()) {
            return new ArrayList<String>();
        }
        return Arrays.stream(rawValue.split("\\|\\|"))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .collect(Collectors.toList());
    }

    public String getLlmBaseUrl() {
        return llmBaseUrl;
    }

    public void setLlmBaseUrl(String llmBaseUrl) {
        this.llmBaseUrl = llmBaseUrl;
    }

    public String getLlmApiKey() {
        return llmApiKey;
    }

    public void setLlmApiKey(String llmApiKey) {
        this.llmApiKey = llmApiKey;
    }

    public String getLlmChatModel() {
        return llmChatModel;
    }

    public void setLlmChatModel(String llmChatModel) {
        this.llmChatModel = llmChatModel;
    }

    public String getLlmEmbeddingModel() {
        return llmEmbeddingModel;
    }

    public void setLlmEmbeddingModel(String llmEmbeddingModel) {
        this.llmEmbeddingModel = llmEmbeddingModel;
    }

    public String getLlmRerankModel() {
        return llmRerankModel;
    }

    public void setLlmRerankModel(String llmRerankModel) {
        this.llmRerankModel = llmRerankModel;
    }

    public String getQdrantUrl() {
        return qdrantUrl;
    }

    public void setQdrantUrl(String qdrantUrl) {
        this.qdrantUrl = qdrantUrl;
    }

    public String getQdrantApiKey() {
        return qdrantApiKey;
    }

    public void setQdrantApiKey(String qdrantApiKey) {
        this.qdrantApiKey = qdrantApiKey;
    }

    public int getQdrantGrpcPort() {
        return qdrantGrpcPort;
    }

    public void setQdrantGrpcPort(int qdrantGrpcPort) {
        this.qdrantGrpcPort = qdrantGrpcPort;
    }

    public String getQdrantPolicyCollection() {
        return qdrantPolicyCollection;
    }

    public void setQdrantPolicyCollection(String qdrantPolicyCollection) {
        this.qdrantPolicyCollection = qdrantPolicyCollection;
    }

    public String getQdrantMetricCollection() {
        return qdrantMetricCollection;
    }

    public void setQdrantMetricCollection(String qdrantMetricCollection) {
        this.qdrantMetricCollection = qdrantMetricCollection;
    }

    public int getLlmEmbeddingDimensions() {
        return llmEmbeddingDimensions;
    }

    public void setLlmEmbeddingDimensions(int llmEmbeddingDimensions) {
        this.llmEmbeddingDimensions = llmEmbeddingDimensions;
    }

    public int getLlmEmbeddingBatchSize() {
        return llmEmbeddingBatchSize;
    }

    public void setLlmEmbeddingBatchSize(int llmEmbeddingBatchSize) {
        this.llmEmbeddingBatchSize = llmEmbeddingBatchSize;
    }

    public boolean isEnableRerank() {
        return enableRerank;
    }

    public void setEnableRerank(boolean enableRerank) {
        this.enableRerank = enableRerank;
    }

    public String getHttpAuthMode() {
        return httpAuthMode;
    }

    public void setHttpAuthMode(String httpAuthMode) {
        this.httpAuthMode = httpAuthMode;
    }

    public int getSessionTtlSeconds() {
        return sessionTtlSeconds;
    }

    public void setSessionTtlSeconds(int sessionTtlSeconds) {
        this.sessionTtlSeconds = sessionTtlSeconds;
    }

    public int getSessionMaxMessages() {
        return sessionMaxMessages;
    }

    public void setSessionMaxMessages(int sessionMaxMessages) {
        this.sessionMaxMessages = sessionMaxMessages;
    }

    public int getChunkPolicyTargetSize() {
        return chunkPolicyTargetSize;
    }

    public void setChunkPolicyTargetSize(int chunkPolicyTargetSize) {
        this.chunkPolicyTargetSize = chunkPolicyTargetSize;
    }

    public int getChunkPolicyOverlap() {
        return chunkPolicyOverlap;
    }

    public void setChunkPolicyOverlap(int chunkPolicyOverlap) {
        this.chunkPolicyOverlap = chunkPolicyOverlap;
    }

    public int getChunkPolicyTableMaxSize() {
        return chunkPolicyTableMaxSize;
    }

    public void setChunkPolicyTableMaxSize(int chunkPolicyTableMaxSize) {
        this.chunkPolicyTableMaxSize = chunkPolicyTableMaxSize;
    }

    public int getChunkMetricTargetSize() {
        return chunkMetricTargetSize;
    }

    public void setChunkMetricTargetSize(int chunkMetricTargetSize) {
        this.chunkMetricTargetSize = chunkMetricTargetSize;
    }

    public int getChunkMetricOverlap() {
        return chunkMetricOverlap;
    }

    public void setChunkMetricOverlap(int chunkMetricOverlap) {
        this.chunkMetricOverlap = chunkMetricOverlap;
    }

    public int getChunkMetricTableMaxSize() {
        return chunkMetricTableMaxSize;
    }

    public void setChunkMetricTableMaxSize(int chunkMetricTableMaxSize) {
        this.chunkMetricTableMaxSize = chunkMetricTableMaxSize;
    }

    public int getRetrievalPolicyTopK() {
        return retrievalPolicyTopK;
    }

    public void setRetrievalPolicyTopK(int retrievalPolicyTopK) {
        this.retrievalPolicyTopK = retrievalPolicyTopK;
    }

    public double getRetrievalPolicyKeywordWeight() {
        return retrievalPolicyKeywordWeight;
    }

    public void setRetrievalPolicyKeywordWeight(double retrievalPolicyKeywordWeight) {
        this.retrievalPolicyKeywordWeight = retrievalPolicyKeywordWeight;
    }

    public double getRetrievalPolicyVectorWeight() {
        return retrievalPolicyVectorWeight;
    }

    public void setRetrievalPolicyVectorWeight(double retrievalPolicyVectorWeight) {
        this.retrievalPolicyVectorWeight = retrievalPolicyVectorWeight;
    }

    public int getRetrievalMetricTopK() {
        return retrievalMetricTopK;
    }

    public void setRetrievalMetricTopK(int retrievalMetricTopK) {
        this.retrievalMetricTopK = retrievalMetricTopK;
    }

    public double getRetrievalMetricKeywordWeight() {
        return retrievalMetricKeywordWeight;
    }

    public void setRetrievalMetricKeywordWeight(double retrievalMetricKeywordWeight) {
        this.retrievalMetricKeywordWeight = retrievalMetricKeywordWeight;
    }

    public double getRetrievalMetricVectorWeight() {
        return retrievalMetricVectorWeight;
    }

    public void setRetrievalMetricVectorWeight(double retrievalMetricVectorWeight) {
        this.retrievalMetricVectorWeight = retrievalMetricVectorWeight;
    }

    public double getChatPolicyTemperature() {
        return chatPolicyTemperature;
    }

    public void setChatPolicyTemperature(double chatPolicyTemperature) {
        this.chatPolicyTemperature = chatPolicyTemperature;
    }

    public int getChatPolicyMaxTokens() {
        return chatPolicyMaxTokens;
    }

    public void setChatPolicyMaxTokens(int chatPolicyMaxTokens) {
        this.chatPolicyMaxTokens = chatPolicyMaxTokens;
    }

    public double getChatPolicyTopP() {
        return chatPolicyTopP;
    }

    public void setChatPolicyTopP(double chatPolicyTopP) {
        this.chatPolicyTopP = chatPolicyTopP;
    }

    public double getChatPolicyPresencePenalty() {
        return chatPolicyPresencePenalty;
    }

    public void setChatPolicyPresencePenalty(double chatPolicyPresencePenalty) {
        this.chatPolicyPresencePenalty = chatPolicyPresencePenalty;
    }

    public String getChatPolicyStopSequences() {
        return chatPolicyStopSequences;
    }

    public void setChatPolicyStopSequences(String chatPolicyStopSequences) {
        this.chatPolicyStopSequences = chatPolicyStopSequences;
    }

    public double getChatMetricTemperature() {
        return chatMetricTemperature;
    }

    public void setChatMetricTemperature(double chatMetricTemperature) {
        this.chatMetricTemperature = chatMetricTemperature;
    }

    public int getChatMetricMaxTokens() {
        return chatMetricMaxTokens;
    }

    public void setChatMetricMaxTokens(int chatMetricMaxTokens) {
        this.chatMetricMaxTokens = chatMetricMaxTokens;
    }

    public double getChatMetricTopP() {
        return chatMetricTopP;
    }

    public void setChatMetricTopP(double chatMetricTopP) {
        this.chatMetricTopP = chatMetricTopP;
    }

    public double getChatMetricPresencePenalty() {
        return chatMetricPresencePenalty;
    }

    public void setChatMetricPresencePenalty(double chatMetricPresencePenalty) {
        this.chatMetricPresencePenalty = chatMetricPresencePenalty;
    }

    public String getChatMetricStopSequences() {
        return chatMetricStopSequences;
    }

    public void setChatMetricStopSequences(String chatMetricStopSequences) {
        this.chatMetricStopSequences = chatMetricStopSequences;
    }
}
