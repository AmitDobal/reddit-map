package com.zeref.mapofreddit.collection.strategy;

import com.zeref.mapofreddit.collection.dto.CollectionRequestDto;
import com.zeref.mapofreddit.collection.dto.CollectionResponseDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.Set;
import java.util.HashSet;

@Slf4j
@Component
public class RedditApiStrategy implements DataCollectionStrategy {

    private static final String STRATEGY_NAME = "REDDIT_API";
    private static final int REQUESTS_PER_MINUTE = 60;
    private static final String REDDIT_API_BASE_URL = "https://oauth.reddit.com";
    private static final String REDDIT_TOKEN_URL = "https://www.reddit.com/api/v1/access_token";

    private int remainingRequests = REQUESTS_PER_MINUTE;
    private long lastResetTime = System.currentTimeMillis();
    private String accessToken;
    private long tokenExpiryTime;

    private final RestTemplate restTemplate;

    @Value("${reddit.client.id}")
    private String clientId;

    @Value("${reddit.client.secret}")
    private String clientSecret;

    @Value("${reddit.user.agent:MapOfReddit/1.0}")
    private String userAgent;

    public RedditApiStrategy(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Override
    public CollectionResponseDto collectData(String subreddit, CollectionRequestDto request) {
        log.info("Collecting data from Reddit API for subreddit: {}", subreddit);

        try {
            // Ensure we have a valid access token
            ensureValidToken();

            // Check rate limits
            if (!isAvailable()) {
                throw new RuntimeException("Rate limit exceeded for Reddit API");
            }

            long startTime = System.currentTimeMillis();
            int recordsCollected = 0;
            int usersFound = 0;

            switch (request.getDataType()) {
                case "comments":
                    Map<String, Object> commentData = collectComments(subreddit, request.getLimit());
                    recordsCollected = (Integer) commentData.get("count");
                    usersFound = (Integer) commentData.get("users");
                    break;
                case "posts":
                    Map<String, Object> postData = collectPosts(subreddit, request.getLimit());
                    recordsCollected = (Integer) postData.get("count");
                    usersFound = (Integer) postData.get("users");
                    break;
                case "subreddits":
                    Map<String, Object> subredditData = collectSubredditInfo(subreddit);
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

            // Always include subreddit info in the raw data
            Map<String, Object> collectedData = getCollectedData(request.getDataType(), subreddit, request.getLimit());
            Map<String, Object> subredditInfo = collectSubredditInfo(subreddit);

            // Merge subreddit info with collected data
            Map<String, Object> combinedData = new HashMap<>(collectedData);
            combinedData.putAll(subredditInfo);

            return new CollectionResponseDto(
                    subreddit,
                    recordsCollected,
                    usersFound,
                    processingTimeStr,
                    "completed",
                    LocalDateTime.now(),
                    null,
                    combinedData);

        } catch (Exception e) {
            log.error("Error collecting data from Reddit API for subreddit: {}", subreddit, e);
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

    private Map<String, Object> collectComments(String subreddit, int limit) {
        log.info("Collecting comments for subreddit: {}", subreddit);

        String url = REDDIT_API_BASE_URL + "/r/" + subreddit + "/comments.json?limit=" + limit;

        HttpHeaders headers = createAuthHeaders();
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            log.info("Reddit API response status: {}", response.getStatusCode());

            Map<String, Object> result = new HashMap<>();
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
                if (data != null) {
                    List<Map<String, Object>> children = (List<Map<String, Object>>) data.get("children");
                    if (children != null) {
                        List<Map<String, Object>> comments = new ArrayList<>();
                        Set<String> uniqueUsers = new HashSet<>();

                        for (Map<String, Object> child : children) {
                            Map<String, Object> commentData = (Map<String, Object>) child.get("data");
                            if (commentData != null) {
                                // Extract comment information
                                Map<String, Object> comment = new HashMap<>();
                                comment.put("id", commentData.get("id"));
                                comment.put("author", commentData.get("author"));
                                comment.put("body", commentData.get("body"));
                                comment.put("score", commentData.get("score"));
                                comment.put("created_utc", commentData.get("created_utc"));
                                comment.put("parent_id", commentData.get("parent_id"));
                                comment.put("link_id", commentData.get("link_id"));

                                comments.add(comment);

                                // Track unique users
                                String author = (String) commentData.get("author");
                                if (author != null && !author.isEmpty() && !"[deleted]".equals(author)) {
                                    uniqueUsers.add(author);
                                }
                            }
                        }

                        result.put("comments", comments);
                        result.put("count", comments.size());
                        result.put("users", uniqueUsers.size());
                        result.put("uniqueUsers", new ArrayList<>(uniqueUsers));

                        log.info("Collected {} comments with {} unique users from subreddit {}",
                                comments.size(), uniqueUsers.size(), subreddit);
                    } else {
                        result.put("comments", new ArrayList<>());
                        result.put("count", 0);
                        result.put("users", 0);
                        result.put("uniqueUsers", new ArrayList<>());
                    }
                } else {
                    result.put("comments", new ArrayList<>());
                    result.put("count", 0);
                    result.put("users", 0);
                    result.put("uniqueUsers", new ArrayList<>());
                }
            } else {
                log.warn("Reddit API returned non-success status: {}", response.getStatusCode());
                result.put("comments", new ArrayList<>());
                result.put("count", 0);
                result.put("users", 0);
                result.put("uniqueUsers", new ArrayList<>());
            }

            return result;
        } catch (Exception e) {
            log.error("Error calling Reddit API for comments: {}", e.getMessage(), e);
            Map<String, Object> result = new HashMap<>();
            result.put("comments", new ArrayList<>());
            result.put("count", 0);
            result.put("users", 0);
            result.put("uniqueUsers", new ArrayList<>());
            return result;
        }
    }

    private Map<String, Object> collectPosts(String subreddit, int limit) {
        log.info("Collecting posts for subreddit: {}", subreddit);

        String url = REDDIT_API_BASE_URL + "/r/" + subreddit + "/hot.json?limit=" + limit;

        HttpHeaders headers = createAuthHeaders();
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            log.info("Reddit API response status: {}", response.getStatusCode());

            Map<String, Object> result = new HashMap<>();
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
                if (data != null) {
                    List<Map<String, Object>> children = (List<Map<String, Object>>) data.get("children");
                    if (children != null) {
                        List<Map<String, Object>> posts = new ArrayList<>();
                        Set<String> uniqueUsers = new HashSet<>();

                        for (Map<String, Object> child : children) {
                            Map<String, Object> postData = (Map<String, Object>) child.get("data");
                            if (postData != null) {
                                // Extract post information
                                Map<String, Object> post = new HashMap<>();
                                post.put("id", postData.get("id"));
                                post.put("author", postData.get("author"));
                                post.put("title", postData.get("title"));
                                post.put("body", postData.get("selftext"));
                                post.put("score", postData.get("score"));
                                post.put("created_utc", postData.get("created_utc"));
                                post.put("num_comments", postData.get("num_comments"));
                                post.put("subreddit", postData.get("subreddit"));

                                posts.add(post);

                                // Track unique users
                                String author = (String) postData.get("author");
                                if (author != null && !author.isEmpty() && !"[deleted]".equals(author)) {
                                    uniqueUsers.add(author);
                                }
                            }
                        }

                        result.put("posts", posts);
                        result.put("count", posts.size());
                        result.put("users", uniqueUsers.size());
                        result.put("uniqueUsers", new ArrayList<>(uniqueUsers));

                        log.info("Collected {} posts with {} unique users from subreddit {}",
                                posts.size(), uniqueUsers.size(), subreddit);
                    } else {
                        result.put("posts", new ArrayList<>());
                        result.put("count", 0);
                        result.put("users", 0);
                        result.put("uniqueUsers", new ArrayList<>());
                    }
                } else {
                    result.put("posts", new ArrayList<>());
                    result.put("count", 0);
                    result.put("users", 0);
                    result.put("uniqueUsers", new ArrayList<>());
                }
            } else {
                log.warn("Reddit API returned non-success status: {}", response.getStatusCode());
                result.put("posts", new ArrayList<>());
                result.put("count", 0);
                result.put("users", 0);
                result.put("uniqueUsers", new ArrayList<>());
            }

            return result;
        } catch (Exception e) {
            log.error("Error calling Reddit API for posts: {}", e.getMessage(), e);
            Map<String, Object> result = new HashMap<>();
            result.put("posts", new ArrayList<>());
            result.put("count", 0);
            result.put("users", 0);
            result.put("uniqueUsers", new ArrayList<>());
            return result;
        }
    }

    private Map<String, Object> collectSubredditInfo(String subreddit) {
        log.info("Collecting subreddit info for: {}", subreddit);

        String url = REDDIT_API_BASE_URL + "/r/" + subreddit + "/about";

        HttpHeaders headers = createAuthHeaders();
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            log.info("Reddit API response status: {}", response.getStatusCode());

            Map<String, Object> result = new HashMap<>();
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
                if (data != null) {
                    result.put("count", 1); // One subreddit
                    Object subscribers = data.get("subscribers");
                    result.put("users", subscribers != null ? subscribers : 0);
                    log.info("Subreddit {} has {} subscribers", subreddit, subscribers);
                } else {
                    result.put("count", 0);
                    result.put("users", 0);
                }
            } else {
                log.warn("Reddit API returned non-success status: {}", response.getStatusCode());
                result.put("count", 0);
                result.put("users", 0);
            }

            return result;
        } catch (Exception e) {
            log.error("Error calling Reddit API for subreddit info: {}", e.getMessage(), e);
            Map<String, Object> result = new HashMap<>();
            result.put("count", 0);
            result.put("users", 0);
            return result;
        }
    }

    private void ensureValidToken() {
        if (accessToken == null || System.currentTimeMillis() > tokenExpiryTime) {
            obtainAccessToken();
        }
    }

    private void obtainAccessToken() {
        log.info("Obtaining Reddit API access token");

        HttpHeaders headers = new HttpHeaders();
        headers.setBasicAuth(clientId, clientSecret);
        headers.set("User-Agent", userAgent);
        headers.set("Content-Type", "application/x-www-form-urlencoded");

        String body = "grant_type=client_credentials";
        HttpEntity<String> entity = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(REDDIT_TOKEN_URL, entity, Map.class);

            if (response.getBody() != null) {
                accessToken = (String) response.getBody().get("access_token");
                int expiresIn = (Integer) response.getBody().get("expires_in");
                tokenExpiryTime = System.currentTimeMillis() + (expiresIn * 1000L);
                log.info("Reddit API access token obtained successfully");
            }
        } catch (Exception e) {
            log.error("Failed to obtain Reddit API access token", e);
            throw new RuntimeException("Failed to authenticate with Reddit API", e);
        }
    }

    private HttpHeaders createAuthHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        headers.set("User-Agent", userAgent);
        return headers;
    }

    private int calculateUniqueUsers(Map<String, Object> data) {
        // This is a simplified calculation
        // In a real implementation, you would extract unique usernames from the
        // response
        Object count = data.get("dist");
        if (count != null) {
            return (Integer) count * 85 / 100; // Assume 85% of posts/comments have unique users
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

    /**
     * Get the collected data based on data type
     */
    private Map<String, Object> getCollectedData(String dataType, String subreddit, int limit) {
        switch (dataType) {
            case "comments":
                return collectComments(subreddit, limit);
            case "posts":
                return collectPosts(subreddit, limit);
            case "subreddits":
                return collectSubredditInfo(subreddit);
            default:
                return new HashMap<>();
        }
    }
}
