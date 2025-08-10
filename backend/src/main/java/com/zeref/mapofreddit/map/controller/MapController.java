package com.zeref.mapofreddit.map.controller;

import com.zeref.mapofreddit.api.docs.MapApiDocs;
import com.zeref.mapofreddit.common.dto.ApiResponseDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/map")
@RequiredArgsConstructor
public class MapController implements MapApiDocs {

    @Override
    @GetMapping("/full")
    public ResponseEntity<ApiResponseDto<Object>> getFullMapData() {
        log.info("Getting full map data");
        // TODO: Implement map data service
        Object mapData = new Object(); // Placeholder
        return ResponseEntity.ok(ApiResponseDto.success(mapData));
    }

    @Override
    @GetMapping("/clusters")
    public ResponseEntity<ApiResponseDto<Object>> getSubredditClusters() {
        log.info("Getting subreddit clusters");
        // TODO: Implement clustering service
        Object clusters = new Object(); // Placeholder
        return ResponseEntity.ok(ApiResponseDto.success(clusters));
    }

    @Override
    @GetMapping("/positions")
    public ResponseEntity<ApiResponseDto<Object>> getMapPositions() {
        log.info("Getting map positions");
        // TODO: Implement positioning service
        Object positions = new Object(); // Placeholder
        return ResponseEntity.ok(ApiResponseDto.success(positions));
    }

    @Override
    @GetMapping("/trending")
    public ResponseEntity<ApiResponseDto<Object>> getTrendingSubreddits() {
        log.info("Getting trending subreddits");
        // TODO: Implement analytics service
        Object trending = new Object(); // Placeholder
        return ResponseEntity.ok(ApiResponseDto.success(trending));
    }
}
