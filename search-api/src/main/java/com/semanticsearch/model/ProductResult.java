package com.semanticsearch.model;


public class ProductResult {

    private String asin;
    private String title;
    private String brand;
    private String description;
    private String categories;
    private double finalPrice;
    private double rating;
    private int reviewsCount;
    private String availability;
    private String imageUrl;
    private String url;
    private double score;

    public String getAsin() { return asin; }
    public void setAsin(String asin) { this.asin = asin; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategories() { return categories; }
    public void setCategories(String categories) { this.categories = categories; }

    public double getFinalPrice() { return finalPrice; }
    public void setFinalPrice(double finalPrice) { this.finalPrice = finalPrice; }

    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }

    public int getReviewsCount() { return reviewsCount; }
    public void setReviewsCount(int reviewsCount) { this.reviewsCount = reviewsCount; }

    public String getAvailability() { return availability; }
    public void setAvailability(String availability) { this.availability = availability; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }
}