package com.codesense.ai.embedding;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service("fastApiEmbeddingService")
@ConditionalOnProperty(name = "codesense.ai.embedding-provider", havingValue = "fastapi")
@RequiredArgsConstructor
public class FastApiEmbeddingService implements EmbeddingService {

    private final WebClient.Builder webClientBuilder;

    @Value("${codesense.ai-service.url:http://localhost:8001}")
    private String aiServiceUrl;

    @Value("${codesense.ai-service.timeout-ms:120000}")
    private long timeoutMs;

    @Value("${embedding.model:${EMBEDDING_MODEL:BAAI/bge-m3}}")
    private String model;

    @Value("${codesense.ai.embedding-dimension:1024}")
    private int dimension;

    @Override
    public float[] generateEmbedding(String text) {
        EmbeddingResponse response = webClientBuilder.build()
            .post()
            .uri(aiServiceUrl.replaceAll("/$", "") + "/api/v1/embeddings/generate")
            .bodyValue(Map.of("texts", List.of(text == null ? "" : text), "model", model))
            .retrieve()
            .bodyToMono(EmbeddingResponse.class)
            .block(Duration.ofMillis(timeoutMs));
        if (response == null || response.getEmbeddings() == null || response.getEmbeddings().isEmpty()) {
            throw new IllegalStateException("AI embedding service returned no embeddings");
        }
        return toFloatArray(response.getEmbeddings().get(0));
    }

    @Override
    public List<float[]> generateEmbeddings(List<String> texts) {
        if (texts == null || texts.isEmpty()) return List.of();
        EmbeddingResponse response = webClientBuilder.build()
            .post()
            .uri(aiServiceUrl.replaceAll("/$", "") + "/api/v1/embeddings/generate")
            .bodyValue(Map.of("texts", texts, "model", model))
            .retrieve()
            .bodyToMono(EmbeddingResponse.class)
            .block(Duration.ofMillis(timeoutMs));
        if (response == null || response.getEmbeddings() == null) {
            throw new IllegalStateException("AI embedding service returned no embeddings");
        }
        List<float[]> vectors = new ArrayList<>(response.getEmbeddings().size());
        for (List<Double> vector : response.getEmbeddings()) vectors.add(toFloatArray(vector));
        return vectors;
    }

    private float[] toFloatArray(List<Double> vector) {
        float[] result = new float[vector.size()];
        for (int i = 0; i < vector.size(); i++) result[i] = vector.get(i).floatValue();
        return result;
    }

    @Override
    public int getDimension() {
        return dimension;
    }

    @Override
    public String getProviderName() {
        return "FastAPI/BGE-M3 — " + model;
    }

    @Data
    private static class EmbeddingResponse {
        private List<List<Double>> embeddings;
        @JsonProperty("dimension") private Integer dimension;
        @JsonProperty("model") private String model;
    }
}
