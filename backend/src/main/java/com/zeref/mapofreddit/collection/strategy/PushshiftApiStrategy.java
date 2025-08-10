package com.zeref.mapofreddit.collection.strategy;

import com.zeref.mapofreddit.collection.dto.CollectionRequestDto;
import com.zeref.mapofreddit.collection.dto.CollectionResponseDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
public class PushshiftApiStrategy implements DataCollectionStrategy {

    private static final String STRATEGY_NAME = "PUSHSHIFT_API";
    private static final int REQUESTS_PER_MINUTE = 1000;
    private int remainingRequests = REQUESTS_PER_MINUTE;
    private long lastResetTime = System.currentTimeMillis();

    @Override
    public CollectionResponseDto collectData(String subreddit, CollectionRequestDto request) {
        log.info("Collecting historical data from Pushshift API for subreddit: {}", subreddit);

        // TODO: Implement actual Pushshift API calls
        // This is a placeholder implementation

        try {
            // Simulate API call for historical data
            Thread.sleep(200);

            // Update rate limit
            remainingRequests--;

            int recordsCollected = request.getLimit();
            if (request.getStartDate() != null && request.getEndDate() != null) {
                // For historical data, we might get more records
                recordsCollected = request.getLimit() * 2;
            }

            return new CollectionResponseDto(
                    subreddit,
                    recordsCollected,
                    recordsCollected * 90 / 100, // Simulate 90% user coverage for historical data
                    "2.5",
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
                    "Historical data collection interrupted");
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
