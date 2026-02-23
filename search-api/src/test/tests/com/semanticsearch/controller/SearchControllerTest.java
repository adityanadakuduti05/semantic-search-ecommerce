package com.semanticsearch.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.semanticsearch.model.ProductResult;
import com.semanticsearch.model.SearchRequest;
import com.semanticsearch.model.SearchResponse;
import com.semanticsearch.service.SearchService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SearchController.class)
@SuppressWarnings("removal")
class SearchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @org.springframework.boot.test.mock.mockito.MockBean
    private SearchService searchService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void search_validQuery_returnsResults() throws Exception {
        ProductResult product = new ProductResult();
        product.setTitle("adidas Ultraboost Running Shoe");
        product.setBrand("adidas");
        product.setScore(0.85);
        product.setFinalPrice(107.00);
        product.setRating(4.6);

        SearchResponse response = new SearchResponse(List.of(product), 1, "45ms");
        when(searchService.search(eq("running shoes"), eq(5))).thenReturn(response);

        SearchRequest request = new SearchRequest();
        request.setQuery("running shoes");
        request.setTopK(5);

        mockMvc.perform(post("/api/v1/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.queryTime").value("45ms"))
                .andExpect(jsonPath("$.results[0].title").value("adidas Ultraboost Running Shoe"))
                .andExpect(jsonPath("$.results[0].brand").value("adidas"))
                .andExpect(jsonPath("$.results[0].score").value(0.85));
    }

    @Test
    void search_emptyResults_returnsEmptyList() throws Exception {
        SearchResponse response = new SearchResponse(List.of(), 0, "10ms");
        when(searchService.search(anyString(), anyInt())).thenReturn(response);

        SearchRequest request = new SearchRequest();
        request.setQuery("nonexistent product xyz");
        request.setTopK(5);

        mockMvc.perform(post("/api/v1/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.results").isEmpty());
    }

    @Test
    void search_serviceThrowsException_returns500() throws Exception {
        when(searchService.search(anyString(), anyInt())).thenThrow(new RuntimeException("OpenSearch down"));

        SearchRequest request = new SearchRequest();
        request.setQuery("running shoes");
        request.setTopK(5);

        mockMvc.perform(post("/api/v1/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isInternalServerError());
    }

    @Test
    void search_defaultTopK_usesTen() throws Exception {
        SearchResponse response = new SearchResponse(List.of(), 0, "10ms");
        when(searchService.search(eq("shoes"), eq(10))).thenReturn(response);

        mockMvc.perform(post("/api/v1/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\": \"shoes\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void search_multipleResults_returnsSortedByScore() throws Exception {
        ProductResult p1 = new ProductResult();
        p1.setTitle("Nike Air Max");
        p1.setScore(0.92);

        ProductResult p2 = new ProductResult();
        p2.setTitle("Adidas Ultraboost");
        p2.setScore(0.85);

        ProductResult p3 = new ProductResult();
        p3.setTitle("Puma RS-X");
        p3.setScore(0.78);

        SearchResponse response = new SearchResponse(List.of(p1, p2, p3), 3, "52ms");
        when(searchService.search(anyString(), anyInt())).thenReturn(response);

        SearchRequest request = new SearchRequest();
        request.setQuery("running shoes");
        request.setTopK(3);

        mockMvc.perform(post("/api/v1/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.results[0].score").value(0.92))
                .andExpect(jsonPath("$.results[1].score").value(0.85))
                .andExpect(jsonPath("$.results[2].score").value(0.78));
    }
}
