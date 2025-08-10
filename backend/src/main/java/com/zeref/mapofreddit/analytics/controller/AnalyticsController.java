package com.zeref.mapofreddit.analytics.controller;

import com.zeref.mapofreddit.api.docs.AnalyticsApiDocs;
import com.zeref.mapofreddit.common.dto.ApiResponseDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController implements AnalyticsApiDocs {

    @Override
    @GetMapping("/trending")
    public ResponseEntity<ApiResponseDto<Object>> getTrendingCommunities(
            @RequestParam(defaultValue = "week") String period,
            @RequestParam(defaultValue = "20") Integer limit) {
        log.info("Getting trending communities for period: {} with limit: {}", period, limit);
        // TODO: Implement analytics service
        Object trending = new Object(); // Placeholder
        return ResponseEntity.ok(ApiResponseDto.success(trending));
    }

    @Override
    @GetMapping("/growth")
    public ResponseEntity<ApiResponseDto<Object>> getCommunityGrowth(
            @RequestParam String subreddit,
            @RequestParam(defaultValue = "month") String period) {
        log.info("Getting growth data for subreddit: {} for period: {}", subreddit, period);
        // TODO: Implement analytics service
        Object growth = new Object(); // Placeholder
        return ResponseEntity.ok(ApiResponseDto.success(growth));
    }

    @Override
    @GetMapping("/user-patterns")
    public ResponseEntity<ApiResponseDto<Object>> getUserPatterns(@RequestParam String subreddit) {
        log.info("Getting user patterns for subreddit: {}", subreddit);
        // TODO: Implement analytics service
        Object patterns = new Object(); // Placeholder
        return ResponseEntity.ok(ApiResponseDto.success(patterns));
    }
}
