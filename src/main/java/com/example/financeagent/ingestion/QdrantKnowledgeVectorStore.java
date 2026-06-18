package com.example.financeagent.ingestion;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.protobuf.Struct;
import com.google.protobuf.Value;
import com.example.financeagent.config.FinanceAgentProperties;
import com.example.financeagent.domain.ChunkRecord;
import com.example.financeagent.domain.ChunkType;
import com.example.financeagent.domain.KnowledgeDomain;
import com.example.financeagent.domain.RetrievedChunk;
import io.qdrant.client.PointIdFactory;
import io.qdrant.client.QdrantClient;
import io.qdrant.client.QdrantGrpcClient;
import io.qdrant.client.ValueFactory;
import io.qdrant.client.VectorsFactory;
import io.qdrant.client.grpc.Collections;
import io.qdrant.client.grpc.Common;
import io.qdrant.client.grpc.JsonWithInt;
import io.qdrant.client.grpc.Points;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;

import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class QdrantKnowledgeVectorStore implements KnowledgeVectorStore, AutoCloseable {

    private final FinanceAgentProperties properties;
    private final QdrantClient client;

    public QdrantKnowledgeVectorStore(FinanceAgentProperties properties) {
        this.properties = properties;
        URI uri = URI.create(properties.getQdrantUrl());
        String host = uri.getHost() == null ? "127.0.0.1" : uri.getHost();
        int port = properties.getQdrantGrpcPort();
        boolean useTls = "https".equalsIgnoreCase(uri.getScheme());
        QdrantGrpcClient.Builder builder = QdrantGrpcClient.newBuilder(host, port, useTls);
        if (properties.getQdrantApiKey() != null && !properties.getQdrantApiKey().trim().isEmpty()) {
            builder.withApiKey(properties.getQdrantApiKey());
        }
        builder.withTimeout(Duration.ofSeconds(30));
        this.client = new QdrantClient(builder.build());
    }

    @Override
    public void ensureCollections() {
        ensureCollection(properties.getQdrantPolicyCollection());
        ensureCollection(properties.getQdrantMetricCollection());
    }

    private void ensureCollection(String collectionName) {
        try {
            Boolean exists = client.collectionExistsAsync(collectionName).get();
            if (Boolean.TRUE.equals(exists)) {
                return;
            }
            Collections.VectorParams vectorParams = Collections.VectorParams.newBuilder()
                    .setSize(properties.getLlmEmbeddingDimensions())
                    .setDistance(Collections.Distance.Cosine)
                    .build();
            try {
                client.createCollectionAsync(collectionName, vectorParams).get();
            } catch (Exception createException) {
                if (isAlreadyExists(createException)) {
                    return;
                }
                throw createException;
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to ensure Qdrant collection: " + collectionName, exception);
        }
    }

    private boolean isAlreadyExists(Exception exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof StatusRuntimeException statusRuntimeException
                    && statusRuntimeException.getStatus().getCode() == Status.Code.ALREADY_EXISTS) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    @Override
    public int upsertChunks(KnowledgeDomain domain, List<ChunkRecord> chunks, List<List<Double>> vectors) {
        String collectionName = collectionName(domain);
        List<Points.PointStruct> points = new ArrayList<Points.PointStruct>();
        for (int index = 0; index < chunks.size(); index++) {
            ChunkRecord chunk = chunks.get(index);
            points.add(
                    Points.PointStruct.newBuilder()
                            .setId(PointIdFactory.id(UUID.nameUUIDFromBytes(chunk.getChunkId().getBytes())))
                            .setVectors(VectorsFactory.vectors(toFloatList(vectors.get(index))))
                            .putAllPayload(payload(chunk))
                            .build()
            );
        }
        try {
            client.upsertAsync(collectionName, points).get();
            return points.size();
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to upsert points to Qdrant", exception);
        }
    }

    @Override
    public List<RetrievedChunk> search(KnowledgeDomain domain, List<Double> queryVector, int topK) {
        Points.SearchPoints search = Points.SearchPoints.newBuilder()
                .setCollectionName(collectionName(domain))
                .addAllVector(toFloatList(queryVector))
                .setLimit(topK)
                .setWithPayload(Points.WithPayloadSelector.newBuilder().setEnable(true).build())
                .build();
        try {
            List<Points.ScoredPoint> results = client.searchAsync(search).get();
            List<RetrievedChunk> hits = new ArrayList<RetrievedChunk>();
            for (Points.ScoredPoint result : results) {
                hits.add(toRetrievedChunk(result, domain));
            }
            return hits;
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to search Qdrant", exception);
        }
    }

    private RetrievedChunk toRetrievedChunk(Points.ScoredPoint point, KnowledgeDomain fallbackDomain) {
        Map<String, JsonWithInt.Value> payload = point.getPayloadMap();
        return new RetrievedChunk(
                readString(payload, "documentId"),
                readString(payload, "documentName"),
                parseDomain(readString(payload, "domain"), fallbackDomain),
                parseChunkType(readString(payload, "chunkType")),
                readString(payload, "text"),
                split(readString(payload, "titlePath")),
                readString(payload, "citationText"),
                split(readString(payload, "keywords")),
                point.getScore(),
                point.getScore()
        );
    }

    private Map<String, JsonWithInt.Value> payload(ChunkRecord chunk) {
        Map<String, JsonWithInt.Value> payload = new HashMap<String, JsonWithInt.Value>();
        payload.put("documentId", ValueFactory.value(chunk.getDocumentId()));
        payload.put("documentName", ValueFactory.value(chunk.getDocumentName()));
        payload.put("domain", ValueFactory.value(chunk.getDomain().name()));
        payload.put("chunkType", ValueFactory.value(chunk.getChunkType().name()));
        payload.put("text", ValueFactory.value(chunk.getText()));
        payload.put("citationText", ValueFactory.value(chunk.getCitationText()));
        payload.put("titlePath", ValueFactory.value(String.join("||", chunk.getTitlePath())));
        payload.put("keywords", ValueFactory.value(String.join("||", chunk.getKeywords())));
        return payload;
    }

    private String readString(Map<String, JsonWithInt.Value> payload, String key) {
        JsonWithInt.Value value = payload.get(key);
        if (value == null) {
            return "";
        }
        return value.getStringValue();
    }

    private List<String> split(String raw) {
        List<String> values = new ArrayList<String>();
        if (raw == null || raw.trim().isEmpty()) {
            return values;
        }
        for (String part : raw.split("\\|\\|")) {
            if (!part.trim().isEmpty()) {
                values.add(part.trim());
            }
        }
        return values;
    }

    private List<Float> toFloatList(List<Double> values) {
        List<Float> floats = new ArrayList<Float>(values.size());
        for (Double value : values) {
            floats.add(value.floatValue());
        }
        return floats;
    }

    private String collectionName(KnowledgeDomain domain) {
        return domain == KnowledgeDomain.POLICY_FLOW
                ? properties.getQdrantPolicyCollection()
                : properties.getQdrantMetricCollection();
    }

    private KnowledgeDomain parseDomain(String rawValue, KnowledgeDomain fallbackDomain) {
        if (rawValue == null || rawValue.trim().isEmpty()) {
            return fallbackDomain;
        }
        try {
            return KnowledgeDomain.valueOf(rawValue.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            return fallbackDomain;
        }
    }

    private ChunkType parseChunkType(String rawValue) {
        if (rawValue == null || rawValue.trim().isEmpty()) {
            return ChunkType.PARAGRAPH;
        }
        try {
            return ChunkType.valueOf(rawValue.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            return ChunkType.PARAGRAPH;
        }
    }

    @Override
    public void close() {
        client.close();
    }
}
