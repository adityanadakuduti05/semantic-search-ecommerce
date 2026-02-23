package com.semanticsearch.service;

import com.semanticsearch.model.ProductResult;
import com.semanticsearch.model.SearchResponse;
import org.opensearch.client.RequestOptions;
import org.opensearch.client.RestHighLevelClient;
import org.opensearch.index.query.QueryBuilders;
import org.opensearch.search.SearchHit;
import org.opensearch.search.builder.SearchSourceBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Core search service that orchestrates vector search.
 * Converts queries to embeddings and executes kNN search against OpenSearch.
 *
 * @author Sri Aditya Nadakuduti
 */
@Service
public class SearchService {

    private final RestHighLevelClient openSearchClient;
    private final EmbeddingClient embeddingClient;

    @Value("${opensearch.index}")
    private String indexName;

    public SearchService(RestHighLevelClient openSearchClient, EmbeddingClient embeddingClient) {
        this.openSearchClient = openSearchClient;
        this.embeddingClient = embeddingClient;
    }

    public SearchResponse search(String query, int topK) throws IOException {
        long startTime = System.currentTimeMillis();

        // Convert search query to vector
        List<Double> queryVector = embeddingClient.getEmbedding(query);

        //  Build kNN search query
        SearchSourceBuilder sourceBuilder = new SearchSourceBuilder();
        sourceBuilder.query(QueryBuilders.wrapperQuery(
                "{\"knn\": {\"embedding\": {\"vector\": " + queryVector + ", \"k\": " + topK + "}}}"
        ));
        sourceBuilder.size(topK);

        // Use fully qualified name to avoid conflict with our SearchRequest model
        org.opensearch.action.search.SearchRequest osRequest =
                new org.opensearch.action.search.SearchRequest(indexName);
        osRequest.source(sourceBuilder);

        //  Execute search
        org.opensearch.action.search.SearchResponse osResponse =
                openSearchClient.search(osRequest, RequestOptions.DEFAULT);

        //  Convert results
        List<ProductResult> results = new ArrayList<>();
        for (SearchHit hit : osResponse.getHits().getHits()) {
            Map<String, Object> source = hit.getSourceAsMap();
            ProductResult product = new ProductResult();
            product.setAsin((String) source.getOrDefault("asin", ""));
            product.setTitle((String) source.getOrDefault("title", ""));
            product.setBrand((String) source.getOrDefault("brand", ""));
            product.setDescription((String) source.getOrDefault("description", ""));
            product.setCategories((String) source.getOrDefault("categories", ""));
            product.setFinalPrice(toDouble(source.get("final_price")));
            product.setRating(toDouble(source.get("rating")));
            product.setReviewsCount(toInt(source.get("reviews_count")));
            product.setAvailability((String) source.getOrDefault("availability", ""));
            product.setImageUrl((String) source.getOrDefault("image_url", ""));
            product.setUrl((String) source.getOrDefault("url", ""));
            product.setScore(hit.getScore());
            results.add(product);
        }

        long queryTime = System.currentTimeMillis() - startTime;
        return new SearchResponse(results, results.size(), queryTime + "ms");
    }

    private double toDouble(Object value) {
        if (value instanceof Number) return ((Number) value).doubleValue();
        return 0.0;
    }

    private int toInt(Object value) {
        if (value instanceof Number) return ((Number) value).intValue();
        return 0;
    }
}