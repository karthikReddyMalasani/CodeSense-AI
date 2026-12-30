package com.codesense.ai.llm;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.List;

@Slf4j
@Service("qwenLLMService")
@Primary
@ConditionalOnProperty(name = "codesense.ai.llm-provider", havingValue = "qwen", matchIfMissing = true)
@RequiredArgsConstructor
public class QwenLLMService implements LLMService {

    private final WebClient.Builder webClientBuilder;

    @Value("${llm.endpoint:${AI_SERVICE_URL:http://localhost:8001}}")
    private String endpoint;

    @Value("${llm.model:${LLM_MODEL:Qwen/Qwen2.5-Coder-7B-Instruct}}")
    private String model;

    @Value("${llm.token:${HF_TOKEN:}}")
    private String token;

    @Value("${llm.timeout-ms:${LLM_TIMEOUT_MS:120000}}")
    private long timeoutMs;

    @Value("${llm.retry-count:${LLM_RETRY_COUNT:2}}")
    private int retryCount;

    @Override
    public LLMResponse generate(LLMRequest request) {
        long start = System.currentTimeMillis();
        Exception lastError = null;

        for (int attempt = 0; attempt <= Math.max(0, retryCount); attempt++) {
            try {
                OpenAiRequest body = OpenAiRequest.builder()
                    .model(model)
                    .messages(List.of(new OpenAiRequest.Message("user", request.getPrompt())))
                    .maxTokens(request.getMaxNewTokens())
                    .temperature(request.getTemperature())
                    .build();

                OpenAiResponse response = webClientBuilder.build()
                    .post()
                    .uri(endpoint.replaceAll("/$", "") + "/api/v1/generation/chat")
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                    .headers(headers -> {
                        if (token != null && !token.isBlank()) {
                            headers.setBearerAuth(token);
                        }
                    })
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(OpenAiResponse.class)
                    .block(Duration.ofMillis(timeoutMs));

                if (response == null || response.getChoices() == null || response.getChoices().isEmpty()) {
                    throw new IllegalStateException("Qwen-compatible endpoint returned an empty response");
                }

                String text = response.getChoices().get(0).getMessage().getContent();
                if (text == null || text.isBlank()) {
                    throw new IllegalStateException("Qwen-compatible endpoint returned blank text");
                }

                OpenAiResponse.Usage usage = response.getUsage();
                return LLMResponse.builder()
                    .generatedText(text.trim())
                    .modelId("qwen/" + model)
                    .stopReason(response.getChoices().get(0).getFinishReason())
                    .promptTokens(usage == null ? 0 : usage.getPromptTokens())
                    .generatedTokens(usage == null ? 0 : usage.getCompletionTokens())
                    .totalTokens(usage == null ? 0 : usage.getTotalTokens())
                    .latencyMs(System.currentTimeMillis() - start)
                    .success(true)
                    .build();
            } catch (Exception e) {
                lastError = e;
                log.warn("Qwen provider attempt {} failed: {}", attempt + 1, e.getMessage());
            }
        }

        if (lastError instanceof WebClientResponseException responseException) {
            log.error("Qwen endpoint HTTP {}: {}", responseException.getStatusCode(),
                responseException.getResponseBodyAsString());
        }
        return LLMResponse.error("Qwen provider is unavailable after " + (retryCount + 1) + " attempts");
    }

    @Override
    public String getProviderName() {
        return "Qwen — " + model;
    }

    @Override
    public boolean isAvailable() {
        return endpoint != null && !endpoint.isBlank();
    }

    @Data @lombok.Builder @lombok.NoArgsConstructor @lombok.AllArgsConstructor
    private static class OpenAiRequest {
        private String model;
        private List<Message> messages;
        @JsonProperty("max_tokens") private int maxTokens;
        private double temperature;

        @Data @lombok.NoArgsConstructor @lombok.AllArgsConstructor
        private static class Message {
            private String role;
            private String content;
        }
    }

    @Data @lombok.NoArgsConstructor @lombok.AllArgsConstructor
    private static class OpenAiResponse {
        private List<Choice> choices;
        private Usage usage;

        @Data @JsonIgnoreProperties(ignoreUnknown = true)
        @lombok.NoArgsConstructor @lombok.AllArgsConstructor
        static class Choice {
            private Message message;
            @JsonProperty("finish_reason") private String finishReason;
        }

        @Data @JsonIgnoreProperties(ignoreUnknown = true)
        @lombok.NoArgsConstructor @lombok.AllArgsConstructor
        static class Message {
            private String role;
            private String content;
        }

        @Data @JsonIgnoreProperties(ignoreUnknown = true)
        @lombok.NoArgsConstructor @lombok.AllArgsConstructor
        static class Usage {
            @JsonProperty("prompt_tokens") private int promptTokens;
            @JsonProperty("completion_tokens") private int completionTokens;
            @JsonProperty("total_tokens") private int totalTokens;
        }
    }
}
