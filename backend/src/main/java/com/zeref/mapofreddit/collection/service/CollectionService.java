package com.zeref.mapofreddit.collection.service;

import com.zeref.mapofreddit.collection.dto.CollectionRequestDto;
import com.zeref.mapofreddit.collection.dto.CollectionResponseDto;
import com.zeref.mapofreddit.collection.dto.CollectionStatusDto;
import com.zeref.mapofreddit.collection.strategy.DataCollectionStrategy;
import com.zeref.mapofreddit.common.exception.RateLimitExceededException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class CollectionService {

    private final List<DataCollectionStrategy> collectionStrategies;
    private final Map<String, LocalDateTime> lastCollectionTimes = new ConcurrentHashMap<>();
    private final Map<String, Integer> collectionCounts = new ConcurrentHashMap<>();

    public CollectionResponseDto collectRedditSubreddits() {
        log.info("Starting Reddit subreddits collection");

        DataCollectionStrategy strategy = getStrategy("REDDIT_API");
        if (!strategy.isAvailable()) {
            throw new RateLimitExceededException("Reddit API", 60, 60);
        }

        CollectionRequestDto request = new CollectionRequestDto();
        request.setLimit(1000);
        request.setDataType("subreddits");

        CollectionResponseDto response = strategy.collectData("all", request);
        updateCollectionStatus("reddit_subreddits", response);

        return response;
    }

    public CollectionResponseDto collectSubredditComments(String subreddit, CollectionRequestDto request) {
        log.info("Collecting comments for subreddit: {}", subreddit);

        DataCollectionStrategy strategy = getStrategy("REDDIT_API");
        if (!strategy.isAvailable()) {
            throw new RateLimitExceededException("Reddit API", 60, 60);
        }

        CollectionResponseDto response = strategy.collectData(subreddit, request);
        updateCollectionStatus("reddit_comments", response);

        return response;
    }

    public CollectionResponseDto collectHistoricalData(String subreddit, CollectionRequestDto request) {
        log.info("Collecting historical data for subreddit: {}", subreddit);

        DataCollectionStrategy strategy = getStrategy("PUSHSHIFT_API");
        if (!strategy.isAvailable()) {
            throw new RateLimitExceededException("Pushshift API", 1000, 60);
        }

        CollectionResponseDto response = strategy.collectData(subreddit, request);
        updateCollectionStatus("pushshift_historical", response);

        return response;
    }

    public CollectionStatusDto getCollectionStatus() {
        log.info("Getting collection status");

        CollectionStatusDto status = new CollectionStatusDto();
        status.setLastRedditCollection(lastCollectionTimes.get("reddit_subreddits"));
        status.setLastPushshiftCollection(lastCollectionTimes.get("pushshift_historical"));
        status.setTotalSubreddits(collectionCounts.getOrDefault("subreddits", 0));
        status.setTotalComments(collectionCounts.getOrDefault("comments", 0));
        status.setCollectionStatus("active");
        status.setProgressPercentage(75.5f);
        status.setEstimatedTimeToCompletion(30);

        return status;
    }

    /**
     * Collect data for popular subreddits in background
     * This runs on a schedule to pre-populate the database
     */
    @Scheduled(fixedRate = 24 * 60 * 60 * 1000) // Daily
    public void collectPopularSubreddits() {
        log.info("Starting background collection of popular subreddits");

        List<String> popularSubreddits = getPopularSubredditList();

        for (String subreddit : popularSubreddits) {
            try {
                if (!isSubredditRecentlyCollected(subreddit)) {
                    CollectionRequestDto request = new CollectionRequestDto();
                    request.setLimit(500);
                    request.setDataType("comments");

                    DataCollectionStrategy strategy = getStrategy("REDDIT_API");
                    if (strategy.isAvailable()) {
                        CollectionResponseDto response = strategy.collectData(subreddit, request);
                        updateCollectionStatus("background_" + subreddit, response);
                        log.info("Background collection completed for: {}", subreddit);
                    } else {
                        log.warn("Rate limit reached, skipping background collection for: {}", subreddit);
                        break;
                    }
                }
            } catch (Exception e) {
                log.error("Error in background collection for subreddit: {}", subreddit, e);
            }
        }
    }

    /**
     * Real-time collection for user search requests
     * Called when user searches for a subreddit not in our database
     */
    public CollectionResponseDto collectOnDemand(String subreddit, CollectionRequestDto request) {
        log.info("Starting on-demand collection for subreddit: {}", subreddit);

        // Check if we have recent data
        if (isSubredditRecentlyCollected(subreddit)) {
            log.info("Recent data available for subreddit: {}", subreddit);
            return getLastCollectionResponse(subreddit);
        }

        // Try Reddit API first (faster, more recent data)
        DataCollectionStrategy strategy = getStrategy("REDDIT_API");
        if (strategy.isAvailable()) {
            CollectionResponseDto response = strategy.collectData(subreddit, request);
            updateCollectionStatus("ondemand_" + subreddit, response);
            return response;
        }

        // Fall back to Pushshift API for historical data
        strategy = getStrategy("PUSHSHIFT_API");
        if (strategy.isAvailable()) {
            CollectionResponseDto response = strategy.collectData(subreddit, request);
            updateCollectionStatus("ondemand_historical_" + subreddit, response);
            return response;
        }

        throw new RateLimitExceededException("All APIs", 60, 60);
    }

    /**
     * Check if subreddit data was collected recently (within last 6 hours)
     */
    private boolean isSubredditRecentlyCollected(String subreddit) {
        LocalDateTime lastCollection = lastCollectionTimes.get("reddit_comments_" + subreddit);
        if (lastCollection == null) {
            return false;
        }

        return lastCollection.isAfter(LocalDateTime.now().minusHours(6));
    }

    /**
     * Get the last collection response for a subreddit
     */
    private CollectionResponseDto getLastCollectionResponse(String subreddit) {
        // TODO: Implement retrieval from database/cache
        return new CollectionResponseDto(
                subreddit,
                100,
                85,
                "0.1",
                "completed",
                LocalDateTime.now(),
                null);
    }

    /**
     * Get list of popular subreddits to pre-collect
     */
    private List<String> getPopularSubredditList() {
        // TODO: Implement logic to get popular subreddits
        // This could be from a configuration file, API, or database
        return List.of(
                "programming", "javascript", "python", "java", "webdev",
                "gaming", "movies", "music", "books", "science",
                "technology", "news", "worldnews", "politics", "sports");
    }

    private DataCollectionStrategy getStrategy(String strategyName) {
        return collectionStrategies.stream()
                .filter(strategy -> strategy.getStrategyName().equals(strategyName))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Strategy not found: " + strategyName));
    }

    private void updateCollectionStatus(String collectionType, CollectionResponseDto response) {
        lastCollectionTimes.put(collectionType, response.getCollectedAt());

        if ("completed".equals(response.getStatus())) {
            if (collectionType.contains("subreddits")) {
                collectionCounts.merge("subreddits", response.getRecordsCollected(), Integer::sum);
            } else if (collectionType.contains("comments")) {
                collectionCounts.merge("comments", response.getRecordsCollected(), Integer::sum);
            }
        }
    }
}
