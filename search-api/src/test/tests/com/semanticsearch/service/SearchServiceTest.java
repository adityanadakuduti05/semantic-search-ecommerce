package com.semanticsearch.service;

import com.semanticsearch.model.SearchResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.opensearch.client.RestHighLevelClient;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class SearchServiceTest {

    @Mock
    private RestHighLevelClient openSearchClient;

    @Mock
    private EmbeddingClient embeddingClient;

    private SearchService searchService;

    @BeforeEach
    void setUp() throws Exception {
        searchService = new SearchService(openSearchClient, embeddingClient);
        // Set indexName via reflection
        java.lang.reflect.Field field = SearchService.class.getDeclaredField("indexName");
        field.setAccessible(true);
        field.set(searchService, "products");
    }

    @Test
    void search_callsEmbeddingClient() throws Exception {
        when(embeddingClient.getEmbedding("running shoes")).thenReturn(List.of(0.1, 0.2, 0.3));
        when(openSearchClient.search(any(), any())).thenThrow(new IOException("expected"));

        assertThrows(IOException.class, () -> searchService.search("running shoes", 5));
        verify(embeddingClient).getEmbedding("running shoes");
    }

    @Test
    void search_embeddingClientFails_throwsException() {
        when(embeddingClient.getEmbedding("test")).thenThrow(new RuntimeException("Service down"));

        assertThrows(RuntimeException.class, () -> searchService.search("test", 5));
    }

    @Test
    void search_openSearchDown_throwsIOException() throws Exception {
        when(embeddingClient.getEmbedding("test")).thenReturn(List.of(0.1, 0.2));
        when(openSearchClient.search(any(), any())).thenThrow(new IOException("Connection refused"));

        assertThrows(IOException.class, () -> searchService.search("test", 5));
    }

    @Test
    void search_passesCorrectQueryToEmbeddingClient() throws Exception {
        String query = "wireless headphones";
        when(embeddingClient.getEmbedding(query)).thenReturn(List.of(0.1, 0.2));
        when(openSearchClient.search(any(), any())).thenThrow(new IOException("expected"));

        assertThrows(IOException.class, () -> searchService.search(query, 10));
        verify(embeddingClient).getEmbedding(query);
    }
}