package com.semanticsearch.controller;

import com.semanticsearch.model.SearchRequest;
import com.semanticsearch.model.SearchResponse;
import com.semanticsearch.service.SearchService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Main entry point for the Semantic Search API.
 * Bootstraps the Spring Boot application.
 *
 * @author Sri Aditya Nadakuduti
 */
@RestController
@RequestMapping("/api/v1")
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @PostMapping("/search")
    public ResponseEntity<SearchResponse> search(@RequestBody SearchRequest request) {
        try {
            SearchResponse response = searchService.search(
                    request.getQuery(),
                    request.getTopK()
            );
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}
