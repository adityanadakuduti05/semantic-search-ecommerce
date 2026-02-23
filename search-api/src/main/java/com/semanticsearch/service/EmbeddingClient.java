package com.semanticsearch.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;

/**
 * HTTP client for the FastAPI embedding service.
 * Sends text to the embedding service and receives 384-dimensional vectors.
 *
 * @author Sri Aditya Nadakuduti
 */
@Service
public class EmbeddingClient {

    private final WebClient webClient;

    public EmbeddingClient(@Value("${embedding.service.url}") String embeddingServiceUrl) {
        this.webClient = WebClient.builder()
                .baseUrl(embeddingServiceUrl)
                .build();
    }

    @SuppressWarnings("unchecked")
    public List<Double> getEmbedding(String text) {
        Map<String, Object> response = webClient.post()
                .uri("/embed")
                .bodyValue(Map.of("text", text))
                .retrieve()
                .bodyToMono(Map.class)
                .block();

        return (List<Double>) response.get("embedding");
    }
}