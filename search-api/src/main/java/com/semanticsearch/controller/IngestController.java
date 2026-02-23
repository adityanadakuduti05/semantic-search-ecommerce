package com.semanticsearch.controller;

import com.semanticsearch.service.EmbeddingClient;
import org.opensearch.client.RequestOptions;
import org.opensearch.client.RestHighLevelClient;
import org.opensearch.client.indices.CreateIndexRequest;
import org.opensearch.client.indices.GetIndexRequest;
import org.opensearch.action.index.IndexRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST controller for product data ingestion.
 * Exposes POST /api/v1/ingest to index products into OpenSearch.
 *
 * @author Sri Aditya Nadakuduti
 */
@RestController
@RequestMapping("/api/v1")
public class IngestController {

    private final RestHighLevelClient openSearchClient;
    private final EmbeddingClient embeddingClient;

    @Value("${opensearch.index}")
    private String indexName;

    public IngestController(RestHighLevelClient openSearchClient, EmbeddingClient embeddingClient) {
        this.openSearchClient = openSearchClient;
        this.embeddingClient = embeddingClient;
    }

    @PostMapping("/ingest")
    public ResponseEntity<Map<String, Object>> ingest(@RequestBody List<Map<String, String>> products) {
        try {
            // Create index if not exists
            boolean exists = openSearchClient.indices().exists(
                    new GetIndexRequest(indexName), RequestOptions.DEFAULT);
            if (!exists) {
                CreateIndexRequest createReq = new CreateIndexRequest(indexName);
                createReq.source(Map.of(
                        "settings", Map.of("index", Map.of("knn", true)),
                        "mappings", Map.of("properties", Map.of(
                                "embedding", Map.of(
                                        "type", "knn_vector",
                                        "dimension", 384,
                                        "method", Map.of("name", "hnsw", "engine", "lucene", "space_type", "cosinesimil")
                                )
                        ))
                ));
                openSearchClient.indices().create(createReq, RequestOptions.DEFAULT);
            }

            int count = 0;
            for (Map<String, String> product : products) {
                String text = String.join(" ",
                        product.getOrDefault("title", ""),
                        product.getOrDefault("brand", ""),
                        product.getOrDefault("description", ""),
                        product.getOrDefault("categories", ""));

                List<Double> embedding = embeddingClient.getEmbedding(text);

                Map<String, Object> doc = new java.util.HashMap<>(product);
                doc.put("embedding", embedding);

                openSearchClient.index(
                        new IndexRequest(indexName).source(doc), RequestOptions.DEFAULT);
                count++;
            }

            return ResponseEntity.ok(Map.of("indexed", count, "status", "success"));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }
}