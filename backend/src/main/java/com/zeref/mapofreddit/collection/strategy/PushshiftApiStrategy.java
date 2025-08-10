package com.zeref.mapofreddit.collection.strategy;

import com.zeref.mapofreddit.collection.dto.CollectionRequestDto;
import com.zeref.mapofreddit.collection.dto.CollectionResponseDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class PushshiftApiStrategy implements DataCollectionStrategy {

    private static final String STRATEGY_NAME = "PUSHSHIFT_API";
    private static final int REQUESTS_PER_MINUTE = 1000;
    private static final String PUSHSHIFT_API_BASE_URL = "http://api.pushshift.io/reddit";

    private int remainingRequests = REQUESTS_PER_MINUTE;
    private long lastResetTime = System.currentTimeMillis();

    private final RestTemplate restTemplate;

    public PushshiftApiStrategy(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Override
    public CollectionResponseDto collectData(String subreddit, CollectionRequestDto request) {
        log.info("Collecting historical data from Pushshift API for subreddit: {}", subreddit);

        try {
            // Check rate limits
            if (!isAvailable()) {
                throw new RuntimeException("Rate limit exceeded for Pushshift API");
            }

            long startTime = System.currentTimeMillis();
            int recordsCollected = 0;
            int usersFound = 0;

            switch (request.getDataType()) {
                case "comments":
                    Map<String, Object> commentData = collectHistoricalComments(subreddit, request);
                    recordsCollected = (Integer) commentData.get("count");
                    usersFound = (Integer) commentData.get("users");
                    break;
                case "posts":
                    Map<String, Object> postData = collectHistoricalPosts(subreddit, request);
                    recordsCollected = (Integer) postData.get("count");
                    usersFound = (Integer) postData.get("users");
                    break;
                case "subreddits":
                    Map<String, Object> subredditData = collectHistoricalSubredditInfo(subreddit, request);
                    recordsCollected = (Integer) subredditData.get("count");
                    usersFound = (Integer) subredditData.get("users");
                    break;
                default:
                    throw new IllegalArgumentException("Unsupported data type: " + request.getDataType());
            }

            // Update rate limit
            remainingRequests--;

            long processingTime = System.currentTimeMillis() - startTime;
            String processingTimeStr = String.format("%.2f", processingTime / 1000.0);

            return new CollectionResponseDto(
                    subreddit,
                    recordsCollected,
                    usersFound,
                    processingTimeStr,
                    "completed",
                    LocalDateTime.now(),
                    null,
                    null);

        } catch (Exception e) {
            log.error("Error collecting historical data from Pushshift API for subreddit: {}", subreddit, e);
            return new CollectionResponseDto(
                    subreddit,
                    0,
                    0,
                    "0.0",
                    "failed",
                    LocalDateTime.now(),
                    e.getMessage(),
                    null);
        }
    }

    private Map<String, Object> collectHistoricalComments(String subreddit, CollectionRequestDto request) {
        log.info("Collecting historical comments for subreddit: {}", subreddit);

        StringBuilder urlBuilder = new StringBuilder(PUSHSHIFT_API_BASE_URL);
        urlBuilder.append("/search/comment/?subreddit=").append(subreddit);
        urlBuilder.append("&size=").append(request.getLimit());

        // Add time constraints if provided
        if (request.getStartDate() != null) {
            long startEpoch = request.getStartDate().toEpochSecond(ZoneOffset.UTC);
            urlBuilder.append("&after=").append(startEpoch);
        }

        if (request.getEndDate() != null) {
            long endEpoch = request.getEndDate().toEpochSecond(ZoneOffset.UTC);
            urlBuilder.append("&before=").append(endEpoch);
        }

        String url = urlBuilder.toString();
        log.info("Pushshift API URL: {}", url);

        HttpHeaders headers = new HttpHeaders();
        headers.set("User-Agent", "MapOfReddit/1.0");
        headers.set("Accept", "application/json");
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            log.info("Pushshift API response status: {}", response.getStatusCode());

            if (response.getStatusCode().is2xxSuccessful()) {
                return processPushshiftResponse(response);
            } else {
                log.warn("Pushshift API returned non-success status: {}", response.getStatusCode());
                return createEmptyResponse();
            }
        } catch (Exception e) {
            log.error("Error calling Pushshift API for comments: {}", e.getMessage(), e);
            return createEmptyResponse();
        }
    }

    private Map<String, Object> processPushshiftResponse(ResponseEntity<Map> response) {
        Map<String, Object> result = new HashMap<>();

        if (response.getBody() != null) {
            List<Map<String, Object>> data = (List<Map<String, Object>>) response.getBody().get("data");
            if (data != null) {
                result.put("count", data.size());
                result.put("users", calculateUniqueUsersFromHistoricalData(data));
            } else {
                result.put("count", 0);
                result.put("users", 0);
            }
        } else {
            result.put("count", 0);
            result.put("users", 0);
        }

        return result;
    }

    private Map<String, Object> createEmptyResponse() {
        Map<String, Object> result = new HashMap<>();
        result.put("count", 0);
        result.put("users", 0);
        return result;
    }

    private Map<String, Object> collectHistoricalPosts(String subreddit, CollectionRequestDto request) {
        log.info("Collecting historical posts for subreddit: {}", subreddit);

        StringBuilder urlBuilder = new StringBuilder(PUSHSHIFT_API_BASE_URL);
        urlBuilder.append("/search/submission/?subreddit=").append(subreddit);
        urlBuilder.append("&size=").append(request.getLimit());

        // Add time constraints if provided
        if (request.getStartDate() != null) {
            long startEpoch = request.getStartDate().toEpochSecond(ZoneOffset.UTC);
            urlBuilder.append("&after=").append(startEpoch);
        }

        if (request.getEndDate() != null) {
            long endEpoch = request.getEndDate().toEpochSecond(ZoneOffset.UTC);
            urlBuilder.append("&before=").append(endEpoch);
        }

        String url = urlBuilder.toString();
        log.info("Pushshift API URL: {}", url);

        HttpHeaders headers = new HttpHeaders();
        headers.set("User-Agent", "MapOfReddit/1.0");
        headers.set("Accept", "application/json");
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            log.info("Pushshift API response status: {}", response.getStatusCode());

            if (response.getStatusCode().is2xxSuccessful()) {
                return processPushshiftResponse(response);
            } else {
                log.warn("Pushshift API returned non-success status: {}", response.getStatusCode());
                return createEmptyResponse();
            }
        } catch (Exception e) {
            log.error("Error calling Pushshift API for posts: {}", e.getMessage(), e);
            return createEmptyResponse();
        }
    }

    private Map<String, Object> collectHistoricalSubredditInfo(String subreddit, CollectionRequestDto request) {
        log.info("Collecting historical subreddit info for: {}", subreddit);

        // Pushshift doesn't have a direct subreddit info endpoint
        // We'll collect some basic stats from recent posts
        StringBuilder urlBuilder = new StringBuilder(PUSHSHIFT_API_BASE_URL);
        urlBuilder.append("/search/submission/?subreddit=").append(subreddit);
        urlBuilder.append("&size=1"); // Just get one post to check if subreddit exists

        String url = urlBuilder.toString();
        log.info("Pushshift API URL: {}", url);

        HttpHeaders headers = new HttpHeaders();
        headers.set("User-Agent", "MapOfReddit/1.0");
        headers.set("Accept", "application/json");
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            log.info("Pushshift API response status: {}", response.getStatusCode());

            if (response.getStatusCode().is2xxSuccessful()) {
                Map<String, Object> result = new HashMap<>();
                if (response.getBody() != null) {
                    List<Map<String, Object>> data = (List<Map<String, Object>>) response.getBody().get("data");
                    if (data != null && !data.isEmpty()) {
                        result.put("count", 1); // Subreddit exists
                        result.put("users", estimateSubredditUsers(data));
                    } else {
                        result.put("count", 0);
                        result.put("users", 0);
                    }
                } else {
                    result.put("count", 0);
                    result.put("users", 0);
                }
                return result;
            } else {
                log.warn("Pushshift API returned non-success status: {}", response.getStatusCode());
                return createEmptyResponse();
            }
        } catch (Exception e) {
            log.error("Error calling Pushshift API for subreddit info: {}", e.getMessage(), e);
            return createEmptyResponse();
        }
    }

    private int calculateUniqueUsersFromHistoricalData(List<Map<String, Object>> data) {
        // Extract unique usernames from the historical data
        return data.stream()
                .map(post -> post.get("author"))
                .filter(author -> author != null && !"deleted".equals(author) && !"[deleted]".equals(author))
                .distinct()
                .mapToInt(author -> 1)
                .sum();
    }

    private int estimateSubredditUsers(List<Map<String, Object>> data) {
        // Estimate based on the first post's score and comments
        if (!data.isEmpty()) {
            Map<String, Object> firstPost = data.get(0);
            Object score = firstPost.get("score");
            Object numComments = firstPost.get("num_comments");

            int estimatedUsers = 0;
            if (score != null) {
                estimatedUsers += (Integer) score;
            }
            if (numComments != null) {
                estimatedUsers += (Integer) numComments;
            }

            return Math.max(estimatedUsers, 100); // Minimum estimate
        }
        return 0;
    }

    @Override
    public String getStrategyName() {
        return STRATEGY_NAME;
    }

    @Override
    public boolean isAvailable() {
        if (System.currentTimeMillis() - lastResetTime > 60000) {
            remainingRequests = REQUESTS_PER_MINUTE;
            lastResetTime = System.currentTimeMillis();
        }
        return remainingRequests > 0;
    }

    @Override
    public RateLimitInfo getRateLimitInfo() {
        if (System.currentTimeMillis() - lastResetTime > 60000) {
            remainingRequests = REQUESTS_PER_MINUTE;
            lastResetTime = System.currentTimeMillis();
        }
        long resetTime = lastResetTime + 60000;
        return new RateLimitInfo(REQUESTS_PER_MINUTE, remainingRequests, resetTime);
    }
}
