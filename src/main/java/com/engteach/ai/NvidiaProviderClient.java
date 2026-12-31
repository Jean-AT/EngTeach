package com.engteach.ai;

import com.engteach.config.NvidiaProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public final class NvidiaProviderClient implements AiProvider {

    private static final String LIGHTNING = "nvidia/nemotron-3.5-lightning-30b-a3b";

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
        boolean lightning = LIGHTNING.equals(properties.model());
        ChatCompletionResponse response = restClient
                .post()
                .uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ChatCompletionRequest(
                        properties.model(),
                        List.of(
                                new ChatMessage("system", request.systemInstructions()),
                                new ChatMessage("user", request.userContent())),
                        request.maxTokens(),
                        lightning ? new TemplateOptions(false) : null,
                        lightning ? 0.1 : null))
                .retrieve()
                .body(ChatCompletionResponse.class);
        if (response == null
                || response.choices() == null
                || response.choices().isEmpty()
                || response.choices().getFirst() == null
                || response.choices().getFirst().message() == null) {
            throw new IllegalArgumentException("NVIDIA provider returned no completion");
        }
        String content = response.choices().getFirst().message().content();
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("NVIDIA provider returned empty content");
        }
        return new AiProviderResult(content, properties.model());
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private record ChatCompletionRequest(
            String model,
            List<ChatMessage> messages,
            @JsonProperty("max_tokens") int maxTokens,
            @JsonProperty("chat_template_kwargs") TemplateOptions templateOptions,
            Double temperature) {}

    private record TemplateOptions(@JsonProperty("enable_thinking") boolean enableThinking) {}

    private record ChatMessage(String role, String content) {}

    private record ChatCompletionResponse(List<Choice> choices) {}

    private record Choice(ChatMessage message) {}
}
