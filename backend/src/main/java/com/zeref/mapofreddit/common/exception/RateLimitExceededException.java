package com.zeref.mapofreddit.common.exception;

public class RateLimitExceededException extends RuntimeException {

    public RateLimitExceededException(String message) {
        super(message);
    }

    public RateLimitExceededException(String api, int limit, int resetTime) {
        super(String.format("Rate limit exceeded for %s. Limit: %d requests, Reset in: %d seconds", api, limit,
                resetTime));
    }
}
