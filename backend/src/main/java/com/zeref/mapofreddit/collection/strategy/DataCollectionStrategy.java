package com.zeref.mapofreddit.collection.strategy;

import com.zeref.mapofreddit.collection.dto.CollectionRequestDto;
import com.zeref.mapofreddit.collection.dto.CollectionResponseDto;

public interface DataCollectionStrategy {

    /**
     * Collect data from the external source
     * 
     * @param subreddit Subreddit name to collect data for
     * @param request   Collection request parameters
     * @return Collection response with results
     */
    CollectionResponseDto collectData(String subreddit, CollectionRequestDto request);

    /**
     * Get the strategy name/type
     * 
     * @return Strategy identifier
     */
    String getStrategyName();

    /**
     * Check if the strategy is available/healthy
     * 
     * @return true if available, false otherwise
     */
    boolean isAvailable();

    /**
     * Get the rate limit information
     * 
     * @return Rate limit details
     */
    RateLimitInfo getRateLimitInfo();

    /**
     * Rate limit information
     */
    class RateLimitInfo {
        private final int requestsPerMinute;
        private final int remainingRequests;
        private final long resetTime;

        public RateLimitInfo(int requestsPerMinute, int remainingRequests, long resetTime) {
            this.requestsPerMinute = requestsPerMinute;
            this.remainingRequests = remainingRequests;
            this.resetTime = resetTime;
        }

        public int getRequestsPerMinute() {
            return requestsPerMinute;
        }

        public int getRemainingRequests() {
            return remainingRequests;
        }

        public long getResetTime() {
            return resetTime;
        }
    }
}
