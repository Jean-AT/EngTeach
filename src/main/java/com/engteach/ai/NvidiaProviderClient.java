package com.engteach.ai;

import com.engteach.config.NvidiaProperties;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public final class NvidiaProviderClient implements AiProvider {

    private final RestClient restClient;
    private final NvidiaProperties properties;

    public NvidiaProviderClient(RestClient.Builder restClientBuilder, NvidiaProperties properties) {
        this.restClient = restClientBuilder
                .baseUrl(properties.baseUrl())
                .defaultHeaders(headers -> headers.setBearerAuth(properties.apiKey()))
                .build();
        this.properties = properties;
    }

    @Override
    public boolean isConfigured() {
        return properties.isConfigured();
    }

    @Override
    public AiProviderHealth checkHealth() {
        if (!properties.isConfigured()) {
            return new AiProviderHealth("NOT_CONFIGURED", "NVIDIA_API_KEY is not configured");
        }
        try {
            restClient
                    .get()
                    .uri("/models/{model}", properties.model())
                    .retrieve()
                    .toBodilessEntity();
            return new AiProviderHealth("AVAILABLE", "NVIDIA provider is reachable");
        } catch (RestClientException exception) {
            return new AiProviderHealth("UNAVAILABLE", "NVIDIA provider is unavailable");
        }
    }

    @Override
    public AiProviderResult complete(AiProviderRequest request) {
        if (!properties.isConfigured()) {
            throw new IllegalStateException("NVIDIA provider is not configured");
        }
        ChatCompletionResponse response = restClient
                .post()
                .uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ChatCompletionRequest(
                        properties.model(),
                        List.of(
                                new ChatMessage("system", request.systemInstructions()),
                                new ChatMessage("user", request.userContent())),
                        request.maxTokens()))
                .retrieve()
                .body(ChatCompletionResponse.class);
        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            throw new IllegalStateException("NVIDIA provider returned no completion");
        }
        return new AiProviderResult(response.choices().getFirst().message().content(), properties.model());
    }

    private record ChatCompletionRequest(String model, List<ChatMessage> messages, int max_tokens) {}

    private record ChatMessage(String role, String content) {}

    private record ChatCompletionResponse(List<Choice> choices) {}

    private record Choice(ChatMessage message) {}
}
