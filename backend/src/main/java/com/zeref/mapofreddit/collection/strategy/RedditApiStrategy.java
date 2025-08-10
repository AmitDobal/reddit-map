package com.zeref.mapofreddit.collection.strategy;

import com.zeref.mapofreddit.collection.dto.CollectionRequestDto;
import com.zeref.mapofreddit.collection.dto.CollectionResponseDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
public class RedditApiStrategy implements DataCollectionStrategy {

    private static final String STRATEGY_NAME = "REDDIT_API";
    private static final int REQUESTS_PER_MINUTE = 60;
    private int remainingRequests = REQUESTS_PER_MINUTE;
    private long lastResetTime = System.currentTimeMillis();

    @Override
    public CollectionResponseDto collectData(String subreddit, CollectionRequestDto request) {
        log.info("Collecting data from Reddit API for subreddit: {}", subreddit);

        // TODO: Implement actual Reddit API calls
        // This is a placeholder implementation

        try {
            // Simulate API call
            Thread.sleep(100);

            // Update rate limit
            remainingRequests--;

            return new CollectionResponseDto(
                    subreddit,
                    request.getLimit(),
                    request.getLimit() * 85 / 100, // Simulate 85% user coverage
                    "1.2",
                    "completed",
                    LocalDateTime.now(),
                    null);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new CollectionResponseDto(
                    subreddit,
                    0,
                    0,
                    "0.0",
                    "failed",
                    LocalDateTime.now(),
                    "Collection interrupted");
        }
    }

    @Override
    public String getStrategyName() {
        return STRATEGY_NAME;
    }

    @Override
    public boolean isAvailable() {
        // Check if we have remaining requests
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
