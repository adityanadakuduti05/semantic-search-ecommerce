package com.semanticsearch.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ModelTest {

    // ── SearchRequest Tests ──

    @Test
    void searchRequest_defaultTopK_isTen() {
        SearchRequest request = new SearchRequest();
        assertEquals(10, request.getTopK());
    }

    @Test
    void searchRequest_setQuery_returnsCorrectValue() {
        SearchRequest request = new SearchRequest();
        request.setQuery("running shoes for men");
        assertEquals("running shoes for men", request.getQuery());
    }

    @Test
    void searchRequest_customTopK_overridesDefault() {
        SearchRequest request = new SearchRequest();
        request.setTopK(5);
        assertEquals(5, request.getTopK());
    }

    // ── ProductResult Tests ──

    @Test
    void productResult_setAllFields_allGettersWork() {
        ProductResult p = new ProductResult();
        p.setAsin("B07S8NRRWR");
        p.setTitle("adidas Ultraboost");
        p.setBrand("adidas");
        p.setDescription("Men's running shoe");
        p.setCategories("Shoes, Athletic, Running");
        p.setFinalPrice(107.00);
        p.setRating(4.6);
        p.setReviewsCount(1217);
        p.setAvailability("In Stock");
        p.setImageUrl("https://example.com/img.jpg");
        p.setUrl("https://amazon.com/dp/B07S8NRRWR");
        p.setScore(0.85);

        assertEquals("B07S8NRRWR", p.getAsin());
        assertEquals("adidas Ultraboost", p.getTitle());
        assertEquals("adidas", p.getBrand());
        assertEquals("Men's running shoe", p.getDescription());
        assertEquals("Shoes, Athletic, Running", p.getCategories());
        assertEquals(107.00, p.getFinalPrice());
        assertEquals(4.6, p.getRating());
        assertEquals(1217, p.getReviewsCount());
        assertEquals("In Stock", p.getAvailability());
        assertEquals("https://example.com/img.jpg", p.getImageUrl());
        assertEquals("https://amazon.com/dp/B07S8NRRWR", p.getUrl());
        assertEquals(0.85, p.getScore());
    }

    @Test
    void productResult_defaultValues_areZeroOrNull() {
        ProductResult p = new ProductResult();
        assertNull(p.getTitle());
        assertNull(p.getBrand());
        assertEquals(0.0, p.getFinalPrice());
        assertEquals(0.0, p.getRating());
        assertEquals(0, p.getReviewsCount());
        assertEquals(0.0, p.getScore());
    }

    @Test
    void productResult_score_withinValidRange() {
        ProductResult p = new ProductResult();
        p.setScore(0.95);
        assertTrue(p.getScore() >= 0.0 && p.getScore() <= 1.0);
    }

    // ── SearchResponse Tests ──

    @Test
    void searchResponse_constructorSetsAllFields() {
        ProductResult p1 = new ProductResult();
        p1.setTitle("Product 1");
        ProductResult p2 = new ProductResult();
        p2.setTitle("Product 2");

        SearchResponse response = new SearchResponse(List.of(p1, p2), 2, "45ms");

        assertEquals(2, response.getTotal());
        assertEquals("45ms", response.getQueryTime());
        assertEquals(2, response.getResults().size());
        assertEquals("Product 1", response.getResults().get(0).getTitle());
        assertEquals("Product 2", response.getResults().get(1).getTitle());
    }

    @Test
    void searchResponse_emptyResults_handledCorrectly() {
        SearchResponse response = new SearchResponse(List.of(), 0, "5ms");

        assertEquals(0, response.getTotal());
        assertTrue(response.getResults().isEmpty());
        assertEquals("5ms", response.getQueryTime());
    }

    @Test
    void searchResponse_queryTimeFormat_endsWithMs() {
        SearchResponse response = new SearchResponse(List.of(), 0, "123ms");
        assertTrue(response.getQueryTime().endsWith("ms"));
    }
}
