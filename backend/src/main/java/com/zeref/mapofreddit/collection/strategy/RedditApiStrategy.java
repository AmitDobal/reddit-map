package com.zeref.mapofreddit.collection.strategy;

import com.zeref.mapofreddit.collection.dto.CollectionRequestDto;
import com.zeref.mapofreddit.collection.dto.CollectionResponseDto;
import com.zeref.mapofreddit.collection.dto.SubredditResponseDto;
import com.zeref.mapofreddit.collection.dto.CommentsResponseDto;
import com.zeref.mapofreddit.collection.dto.PostsResponseDto;
import com.zeref.mapofreddit.collection.dto.SubredditInfoDto;
import com.zeref.mapofreddit.collection.dto.CommentDto;
import com.zeref.mapofreddit.collection.dto.PostDto;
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

            // Always collect subreddit info first to get accurate subscriber count
            SubredditResponseDto subredditInfo = collectSubredditInfo(subreddit);
            int actualSubscribers = subredditInfo.getSubscribers() != null ? subredditInfo.getSubscribers() : 0;

            log.info("Subreddit {} has {} actual subscribers", subreddit, actualSubscribers);

            switch (request.getDataType()) {
                case "comments":
                    CommentsResponseDto commentData = collectComments(subreddit, request.getLimit());
                    recordsCollected = commentData.getCount();
                    usersFound = commentData.getUniqueUsers();
                    break;
                case "posts":
                    PostsResponseDto postData = collectPosts(subreddit, request.getLimit());
                    recordsCollected = postData.getCount();
                    usersFound = postData.getUniqueUsers();
                    break;
                case "subreddits":
                    recordsCollected = subredditInfo.getCount();
                    usersFound = actualSubscribers; // Use actual subscriber count
                    break;
                default:
                    throw new IllegalArgumentException("Unsupported data type: " + request.getDataType());
            }

            // Update rate limit
            remainingRequests--;

            long processingTime = System.currentTimeMillis() - startTime;
            String processingTimeStr = String.format("%.2f", processingTime / 1000.0);

            // Create combined data with proper subscriber count
            Map<String, Object> combinedData = new HashMap<>();
            combinedData.put("subredditInfo", subredditInfo);
            combinedData.put("actualSubscribers", actualSubscribers);
            combinedData.put("dataType", request.getDataType());
            combinedData.put("limit", request.getLimit());

            // Add specific data based on type
            switch (request.getDataType()) {
                case "comments":
                    CommentsResponseDto commentData2 = collectComments(subreddit, request.getLimit());
                    combinedData.put("comments", commentData2);
                    break;
                case "posts":
                    PostsResponseDto postData2 = collectPosts(subreddit, request.getLimit());
                    combinedData.put("posts", postData2);
                    break;
            }

            return new CollectionResponseDto(
                    subreddit,
                    recordsCollected,
                    actualSubscribers, // Use actual subscriber count instead of usersFound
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

    private CommentsResponseDto collectComments(String subreddit, int limit) {
        log.info("Collecting comments for subreddit: {}", subreddit);

        String url = REDDIT_API_BASE_URL + "/r/" + subreddit + "/comments.json?limit=" + limit;

        HttpHeaders headers = createAuthHeaders();
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            log.info("Reddit API response status: {}", response.getStatusCode());

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
                if (data != null) {
                    List<Map<String, Object>> children = (List<Map<String, Object>>) data.get("children");
                    if (children != null) {
                        List<CommentDto> comments = new ArrayList<>();
                        Set<String> uniqueUsers = new HashSet<>();

                        for (Map<String, Object> child : children) {
                            Map<String, Object> commentData = (Map<String, Object>) child.get("data");
                            if (commentData != null) {
                                // Extract comment information using DTO
                                CommentDto comment = CommentDto.builder()
                                        .id((String) commentData.get("id"))
                                        .author((String) commentData.get("author"))
                                        .body((String) commentData.get("body"))
                                        .score(safeCastToInteger(commentData.get("score")))
                                        .createdUtc(safeCastToDouble(commentData.get("created_utc")))
                                        .parentId((String) commentData.get("parent_id"))
                                        .linkId((String) commentData.get("link_id"))
                                        .subreddit((String) commentData.get("subreddit"))
                                        .build();

                                comments.add(comment);

                                // Track unique users
                                String author = (String) commentData.get("author");
                                if (author != null && !author.isEmpty() && !"[deleted]".equals(author)) {
                                    uniqueUsers.add(author);
                                }
                            }
                        }

                        log.info("Collected {} comments with {} unique users from subreddit {}",
                                comments.size(), uniqueUsers.size(), subreddit);

                        return CommentsResponseDto.builder()
                                .comments(comments)
                                .count(comments.size())
                                .uniqueUsers(uniqueUsers.size())
                                .uniqueUserList(new ArrayList<>(uniqueUsers))
                                .build();
                    }
                }
            } else {
                log.warn("Reddit API returned non-success status: {}", response.getStatusCode());
            }

            // Return empty response if no data
            return CommentsResponseDto.builder()
                    .comments(new ArrayList<>())
                    .count(0)
                    .uniqueUsers(0)
                    .uniqueUserList(new ArrayList<>())
                    .build();

        } catch (Exception e) {
            log.error("Error calling Reddit API for comments: {}", e.getMessage(), e);
            return CommentsResponseDto.builder()
                    .comments(new ArrayList<>())
                    .count(0)
                    .uniqueUsers(0)
                    .uniqueUserList(new ArrayList<>())
                    .build();
        }
    }

    private PostsResponseDto collectPosts(String subreddit, int limit) {
        log.info("Collecting posts for subreddit: {}", subreddit);

        String url = REDDIT_API_BASE_URL + "/r/" + subreddit + "/hot.json?limit=" + limit;

        HttpHeaders headers = createAuthHeaders();
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            log.info("Reddit API response status: {}", response.getStatusCode());

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
                if (data != null) {
                    List<Map<String, Object>> children = (List<Map<String, Object>>) data.get("children");
                    if (children != null) {
                        List<PostDto> posts = new ArrayList<>();
                        Set<String> uniqueUsers = new HashSet<>();

                        for (Map<String, Object> child : children) {
                            Map<String, Object> postData = (Map<String, Object>) child.get("data");
                            if (postData != null) {
                                // Extract post information using DTO
                                PostDto post = PostDto.builder()
                                        .id((String) postData.get("id"))
                                        .author((String) postData.get("author"))
                                        .title((String) postData.get("title"))
                                        .body((String) postData.get("selftext"))
                                        .score(safeCastToInteger(postData.get("score")))
                                        .createdUtc(safeCastToDouble(postData.get("created_utc")))
                                        .numComments(safeCastToInteger(postData.get("num_comments")))
                                        .subreddit((String) postData.get("subreddit"))
                                        .url((String) postData.get("url"))
                                        .build();

                                posts.add(post);

                                // Track unique users
                                String author = (String) postData.get("author");
                                if (author != null && !author.isEmpty() && !"[deleted]".equals(author)) {
                                    uniqueUsers.add(author);
                                }
                            }
                        }

                        log.info("Collected {} posts with {} unique users from subreddit {}",
                                posts.size(), uniqueUsers.size(), subreddit);

                        return PostsResponseDto.builder()
                                .posts(posts)
                                .count(posts.size())
                                .uniqueUsers(uniqueUsers.size())
                                .uniqueUserList(new ArrayList<>(uniqueUsers))
                                .build();
                    }
                }
            } else {
                log.warn("Reddit API returned non-success status: {}", response.getStatusCode());
            }

            // Return empty response if no data
            return PostsResponseDto.builder()
                    .posts(new ArrayList<>())
                    .count(0)
                    .uniqueUsers(0)
                    .uniqueUserList(new ArrayList<>())
                    .build();

        } catch (Exception e) {
            log.error("Error calling Reddit API for posts: {}", e.getMessage(), e);
            return PostsResponseDto.builder()
                    .posts(new ArrayList<>())
                    .count(0)
                    .uniqueUsers(0)
                    .uniqueUserList(new ArrayList<>())
                    .build();
        }
    }

    private SubredditResponseDto collectSubredditInfo(String subreddit) {
        log.info("Collecting subreddit info for: {}", subreddit);

        String url = REDDIT_API_BASE_URL + "/r/" + subreddit + "/about";

        HttpHeaders headers = createAuthHeaders();
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            log.info("Reddit API response status: {}", response.getStatusCode());

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
                if (data != null) {
                    // Extract subreddit information using DTO
                    SubredditInfoDto subredditInfo = SubredditInfoDto.builder()
                            .name((String) data.get("display_name"))
                            .displayName((String) data.get("display_name"))
                            .description((String) data.get("description"))
                            .subscribers(safeCastToInteger(data.get("subscribers")))
                            .activeUsers(safeCastToInteger(data.get("active_user_count")))
                            .publicDescription((String) data.get("public_description"))
                            .url((String) data.get("url"))
                            .isActive((Boolean) data.get("user_is_subscriber"))
                            .build();

                    Integer subscribers = subredditInfo.getSubscribers();
                    log.info("Subreddit {} has {} actual subscribers", subreddit, subscribers);

                    return SubredditResponseDto.builder()
                            .subredditInfo(subredditInfo)
                            .count(1) // One subreddit
                            .subscribers(subscribers != null ? subscribers : 0)
                            .build();
                }
            } else {
                log.warn("Reddit API returned non-success status: {}", response.getStatusCode());
            }

            // Return empty response if no data
            return SubredditResponseDto.builder()
                    .subredditInfo(null)
                    .count(0)
                    .subscribers(0)
                    .build();

        } catch (Exception e) {
            log.error("Error calling Reddit API for subreddit info: {}", e.getMessage(), e);
            return SubredditResponseDto.builder()
                    .subredditInfo(null)
                    .count(0)
                    .subscribers(0)
                    .build();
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
     * Safely cast an object to Integer, handling null and different number types
     */
    private Integer safeCastToInteger(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Integer) {
            return (Integer) value;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return Integer.valueOf(value.toString());
        } catch (NumberFormatException e) {
            log.warn("Could not convert value to Integer: {}", value);
            return null;
        }
    }

    /**
     * Safely cast an object to Double, handling null and different number types
     */
    private Double safeCastToDouble(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Double) {
            return (Double) value;
        }
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        try {
            return Double.valueOf(value.toString());
        } catch (NumberFormatException e) {
            log.warn("Could not convert value to Double: {}", value);
            return null;
        }
    }
}
