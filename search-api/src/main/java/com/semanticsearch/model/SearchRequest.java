package com.semanticsearch.model;

/**
 * DTO for incoming search requests.
 *
 * @author Sri Aditya Nadakuduti
 */
public class SearchRequest {

    private String query;
    private int topK = 10;

    public SearchRequest() {}

    public String getQuery() { return query; }
    public void setQuery(String query) { this.query = query; }

    public int getTopK() { return topK; }
    public void setTopK(int topK) { this.topK = topK; }
}