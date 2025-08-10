package com.zeref.mapofreddit.collection.service;

import com.zeref.mapofreddit.collection.dto.CollectionRequestDto;
import com.zeref.mapofreddit.collection.dto.CollectionResponseDto;
import com.zeref.mapofreddit.collection.dto.CollectionStatusDto;
import com.zeref.mapofreddit.collection.strategy.DataCollectionStrategy;
import com.zeref.mapofreddit.common.exception.RateLimitExceededException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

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
