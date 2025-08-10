package com.zeref.mapofreddit.collection.controller;

import com.zeref.mapofreddit.api.docs.CollectionApiDocs;
import com.zeref.mapofreddit.collection.dto.CollectionRequestDto;
import com.zeref.mapofreddit.collection.dto.CollectionResponseDto;
import com.zeref.mapofreddit.collection.dto.CollectionStatusDto;
import com.zeref.mapofreddit.collection.service.CollectionService;
import com.zeref.mapofreddit.collection.service.ComprehensiveDataCollectionService;
import com.zeref.mapofreddit.common.dto.ApiResponseDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/collect")
@RequiredArgsConstructor
public class CollectionController implements CollectionApiDocs {

    private final CollectionService collectionService;
    private final ComprehensiveDataCollectionService comprehensiveDataCollectionService;

    @Override
    @PostMapping("/reddit/subreddits")
    public ResponseEntity<ApiResponseDto<CollectionResponseDto>> collectRedditSubreddits() {
        log.info("Starting Reddit subreddits collection");
        CollectionResponseDto result = collectionService.collectRedditSubreddits();
        return ResponseEntity.ok(ApiResponseDto.success(result));
    }

    @Override
    @PostMapping("/reddit/comments/{subreddit}")
    public ResponseEntity<ApiResponseDto<CollectionResponseDto>> collectSubredditComments(
            @PathVariable String subreddit,
            @Valid @RequestBody CollectionRequestDto requestBody) {
        log.info("Collecting comments for subreddit: {}", subreddit);
        CollectionResponseDto result = collectionService.collectSubredditComments(subreddit, requestBody);
        return ResponseEntity.ok(ApiResponseDto.success(result));
    }

    @Override
    @PostMapping("/pushshift/historical/{subreddit}")
    public ResponseEntity<ApiResponseDto<CollectionResponseDto>> collectHistoricalData(
            @PathVariable String subreddit,
            @Valid @RequestBody CollectionRequestDto requestBody) {
        log.info("Collecting historical data for subreddit: {}", subreddit);
        CollectionResponseDto result = collectionService.collectHistoricalData(subreddit, requestBody);
        return ResponseEntity.ok(ApiResponseDto.success(result));
    }

    @Override
    @GetMapping("/status")
    public ResponseEntity<ApiResponseDto<CollectionStatusDto>> getCollectionStatus() {
        log.info("Getting collection status");
        CollectionStatusDto status = collectionService.getCollectionStatus();
        return ResponseEntity.ok(ApiResponseDto.success(status));
    }

    @PostMapping("/comprehensive")
    public ResponseEntity<ApiResponseDto<Object>> startComprehensiveCollection() {
        log.info("Starting comprehensive data collection");
        Map<String, Object> results = comprehensiveDataCollectionService.collectPopularSubredditsInBatches(10);
        return ResponseEntity.ok(ApiResponseDto.success(results));
    }

    @PostMapping("/comprehensive/batch/{batchSize}")
    public ResponseEntity<ApiResponseDto<Object>> startComprehensiveCollectionWithBatchSize(
            @PathVariable int batchSize) {
        log.info("Starting comprehensive data collection with batch size: {}", batchSize);
        Map<String, Object> results = comprehensiveDataCollectionService.collectPopularSubredditsInBatches(batchSize);
        return ResponseEntity.ok(ApiResponseDto.success(results));
    }

    @GetMapping("/statistics")
    public ResponseEntity<ApiResponseDto<Object>> getCollectionStatistics() {
        log.info("Getting comprehensive collection statistics");
        Map<String, Object> stats = comprehensiveDataCollectionService.getCollectionStatistics();
        return ResponseEntity.ok(ApiResponseDto.success(stats));
    }
}
