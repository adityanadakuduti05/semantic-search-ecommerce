package com.semanticsearch.model;

import java.util.List;

/**
 * DTO for search results returned to the client.
 *
 * @author Sri Aditya Nadakuduti
 */
public class SearchResponse {

    private List<ProductResult> results;
    private int total;
    private String queryTime;

    public SearchResponse(List<ProductResult> results, int total, String queryTime) {
        this.results = results;
        this.total = total;
        this.queryTime = queryTime;
    }

    public List<ProductResult> getResults() { return results; }
    public int getTotal() { return total; }
    public String getQueryTime() { return queryTime; }
}