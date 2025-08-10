package com.zeref.mapofreddit.subreddit.controller;

import com.zeref.mapofreddit.api.docs.SubredditApiDocs;
import com.zeref.mapofreddit.common.dto.ApiResponseDto;
import com.zeref.mapofreddit.subreddit.dto.RelatedSubredditDto;
import com.zeref.mapofreddit.subreddit.dto.SubredditDetailsDto;
import com.zeref.mapofreddit.subreddit.dto.SubredditDto;
import com.zeref.mapofreddit.subreddit.dto.SubredditSimilarityDto;
import com.zeref.mapofreddit.subreddit.service.SubredditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/subreddit")
@RequiredArgsConstructor
public class SubredditController implements SubredditApiDocs {

    private final SubredditService subredditService;

    @Override
    @GetMapping("/{name}/details")
    public ResponseEntity<ApiResponseDto<SubredditDetailsDto>> getSubredditDetails(@PathVariable String name) {
        log.info("Getting details for subreddit: {}", name);
        SubredditDetailsDto details = subredditService.getSubredditDetails(name);
        return ResponseEntity.ok(ApiResponseDto.success(details));
    }

    @Override
    @GetMapping("/{name}/related")
    public ResponseEntity<ApiResponseDto<List<RelatedSubredditDto>>> getRelatedSubreddits(
            @PathVariable String name,
            @RequestParam(defaultValue = "20") Integer limit,
            @RequestParam(defaultValue = "0.01") Float minSimilarity) {
        log.info("Getting related subreddits for: {} with limit: {} and min similarity: {}", name, limit,
                minSimilarity);
        List<RelatedSubredditDto> related = subredditService.getRelatedSubreddits(name, limit, minSimilarity);
        return ResponseEntity.ok(ApiResponseDto.success(related));
    }

    @Override
    @GetMapping("/{name}/similarity")
    public ResponseEntity<ApiResponseDto<SubredditSimilarityDto>> getSubredditSimilarity(
            @PathVariable String name,
            @RequestParam String target) {
        log.info("Getting similarity between {} and {}", name, target);
        SubredditSimilarityDto similarity = subredditService.getSubredditSimilarity(name, target);
        return ResponseEntity.ok(ApiResponseDto.success(similarity));
    }

    @Override
    @GetMapping
    public ResponseEntity<ApiResponseDto<Page<SubredditDto>>> getAllSubreddits(Pageable pageable) {
        log.info("Getting all subreddits with pagination: {}", pageable);
        Page<SubredditDto> subreddits = subredditService.getAllSubreddits(pageable);
        return ResponseEntity.ok(ApiResponseDto.success(subreddits));
    }

    // Additional endpoints not in the interface

    @GetMapping("/{name}")
    public ResponseEntity<ApiResponseDto<Object>> getSubredditByName(@PathVariable String name) {
        log.info("Getting subreddit by name: {}", name);
        SubredditDto subreddit = subredditService.getSubredditByName(name);
        return ResponseEntity.ok(ApiResponseDto.success(subreddit));
    }

    @PostMapping
    public ResponseEntity<ApiResponseDto<Object>> createSubreddit(@RequestBody SubredditDto subredditDto) {
        log.info("Creating new subreddit: {}", subredditDto.getName());
        SubredditDto created = subredditService.createSubreddit(subredditDto);
        return ResponseEntity.ok(ApiResponseDto.success(created));
    }

    @PutMapping("/{name}")
    public ResponseEntity<ApiResponseDto<Object>> updateSubreddit(
            @PathVariable String name,
            @RequestBody SubredditDto subredditDto) {
        log.info("Updating subreddit: {}", name);
        SubredditDto updated = subredditService.updateSubreddit(name, subredditDto);
        return ResponseEntity.ok(ApiResponseDto.success(updated));
    }

    @DeleteMapping("/{name}")
    public ResponseEntity<ApiResponseDto<Object>> deleteSubreddit(@PathVariable String name) {
        log.info("Deleting subreddit: {}", name);
        subredditService.deleteSubreddit(name);
        return ResponseEntity.ok(ApiResponseDto.success("Subreddit deleted successfully"));
    }
}
