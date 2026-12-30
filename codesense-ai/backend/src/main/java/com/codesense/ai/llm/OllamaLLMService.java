package com.codesense.ai.llm;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.Map;

@Slf4j
@Service("ollamaLLMService")
@ConditionalOnProperty(name = "codesense.ai.llm-provider", havingValue = "ollama")
@RequiredArgsConstructor
public class OllamaLLMService implements LLMService {

    private final WebClient.Builder webClientBuilder;

    @Value("${ollama.endpoint:http://localhost:11434}")
    private String endpoint;

    @Value("${ollama.model:Qwen/Qwen2.5-Coder-7B-Instruct}")
    private String model;

    @Value("${llm.timeout-ms:${LLM_TIMEOUT_MS:120000}}")
    private long timeoutMs;

    @Override
    public LLMResponse generate(LLMRequest request) {
        long start = System.currentTimeMillis();
        try {
            OllamaResponse response = webClientBuilder.build()
                .post()
                .uri(endpoint.replaceAll("/$", "") + "/api/chat")
                .bodyValue(Map.of(
                    "model", model,
                    "stream", false,
                    "messages", java.util.List.of(Map.of("role", "user", "content", request.getPrompt())),
                    "options", Map.of("temperature", request.getTemperature(), "num_predict", request.getMaxNewTokens())
                ))
                .retrieve()
                .bodyToMono(OllamaResponse.class)
                .block(Duration.ofMillis(timeoutMs));

            if (response == null || response.getMessage() == null || isBlank(response.getMessage().getContent())) {
                return LLMResponse.error("Ollama returned an empty response");
            }
            return LLMResponse.builder()
                .generatedText(response.getMessage().getContent().trim())
                .modelId("ollama/" + model)
                .latencyMs(System.currentTimeMillis() - start)
                .success(true)
                .build();
        } catch (Exception e) {
            log.error("Ollama generation failed: {}", e.getMessage());
            return LLMResponse.error("Ollama-compatible provider is unavailable");
        }
    }

    @Override
    public String getProviderName() {
        return "Ollama — " + model;
    }

    @Override
    public boolean isAvailable() {
        try {
            String value = webClientBuilder.build().get()
                .uri(endpoint.replaceAll("/$", "") + "/api/tags")
                .retrieve()
                .bodyToMono(String.class)
                .block(Duration.ofSeconds(5));
            return value != null;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    @Data @lombok.NoArgsConstructor @lombok.AllArgsConstructor
    private static class OllamaResponse {
        private Message message;
        @JsonProperty("done_reason") private String doneReason;
    }

    @Data @lombok.NoArgsConstructor @lombok.AllArgsConstructor
    private static class Message {
        private String role;
        private String content;
    }
}
