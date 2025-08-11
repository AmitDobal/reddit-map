package com.zeref.mapofreddit.map.controller;

import com.zeref.mapofreddit.api.docs.MapApiDocs;
import com.zeref.mapofreddit.common.dto.ApiResponseDto;
import com.zeref.mapofreddit.map.dto.MapDataDto;
import com.zeref.mapofreddit.map.service.MapDataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/map")
@RequiredArgsConstructor
public class MapController implements MapApiDocs {

    private final MapDataService mapDataService;

    @Override
    @GetMapping("/full")
    public ResponseEntity<ApiResponseDto<Object>> getFullMapData() {
        log.info("Getting full map data");
        MapDataDto mapData = mapDataService.generateFullMapData();
        return ResponseEntity.ok(ApiResponseDto.success(mapData));
    }

    @Override
    @GetMapping("/clusters")
    public ResponseEntity<ApiResponseDto<Object>> getSubredditClusters() {
        log.info("Getting subreddit clusters");
        MapDataDto mapData = mapDataService.generateFullMapData();
        return ResponseEntity.ok(ApiResponseDto.success(mapData.getClusters()));
    }

    @Override
    @GetMapping("/positions")
    public ResponseEntity<ApiResponseDto<Object>> getMapPositions() {
        log.info("Getting map positions");
        MapDataDto mapData = mapDataService.generateFullMapData();
        return ResponseEntity.ok(ApiResponseDto.success(mapData.getNodes()));
    }

    @Override
    @GetMapping("/trending")
    public ResponseEntity<ApiResponseDto<Object>> getTrendingSubreddits() {
        log.info("Getting trending subreddits");
        // TODO: Implement analytics service
        Object trending = new Object(); // Placeholder
        return ResponseEntity.ok(ApiResponseDto.success(trending));
    }

    @GetMapping("/subreddit/{name}")
    public ResponseEntity<ApiResponseDto<Object>> getSubredditMapData(
            @PathVariable String name,
            @RequestParam(defaultValue = "20") Integer limit,
            @RequestParam(defaultValue = "0.001") Float minSimilarity) {
        log.info("Getting map data for subreddit: {} with limit: {} and min similarity: {}",
                name, limit, minSimilarity);
        MapDataDto mapData = mapDataService.generateSubredditMapData(name, limit, minSimilarity);
        return ResponseEntity.ok(ApiResponseDto.success(mapData));
    }
}
