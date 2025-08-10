package com.zeref.mapofreddit.common.util;

public final class Constants {

    private Constants() {
        // Utility class - prevent instantiation
    }

    // API Rate Limits
    public static final int REDDIT_API_RATE_LIMIT = 60; // requests per minute
    public static final int PUSHSHIFT_API_RATE_LIMIT = 1000; // requests per minute
    public static final int INTERNAL_API_RATE_LIMIT = 100; // requests per minute

    // Similarity Thresholds
    public static final float MIN_SIMILARITY_THRESHOLD = 0.01f;
    public static final float STRONG_SIMILARITY_THRESHOLD = 0.5f;

    // Pagination
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

    // Cache TTL (Time To Live) in seconds
    public static final int SIMILARITY_CACHE_TTL = 3600; // 1 hour
    public static final int MAP_POSITIONS_CACHE_TTL = 86400; // 24 hours
    public static final int SEARCH_CACHE_TTL = 900; // 15 minutes

    // Error Codes
    public static final String RATE_LIMIT_EXCEEDED = "RATE_LIMIT_EXCEEDED";
    public static final String RESOURCE_NOT_FOUND = "RESOURCE_NOT_FOUND";
    public static final String VALIDATION_ERROR = "VALIDATION_ERROR";
    public static final String INTERNAL_ERROR = "INTERNAL_ERROR";

    // API Names
    public static final String REDDIT_API = "reddit";
    public static final String PUSHSHIFT_API = "pushshift";
    public static final String INTERNAL_API = "internal";
}
