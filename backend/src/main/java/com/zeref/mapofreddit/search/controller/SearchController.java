package com.zeref.mapofreddit.search.controller;

import com.zeref.mapofreddit.api.docs.SearchApiDocs;
import com.zeref.mapofreddit.common.dto.ApiResponseDto;
import com.zeref.mapofreddit.subreddit.dto.SubredditDto;
import com.zeref.mapofreddit.subreddit.service.SubredditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchController implements SearchApiDocs {

    private final SubredditService subredditService;

    @Override
    @GetMapping("/subreddit")
    public ResponseEntity<ApiResponseDto<Object>> searchSubreddits(@RequestParam String q) {
        log.info("Searching subreddits with query: {}", q);
        List<SubredditDto> results = subredditService.searchSubreddits(q);
        return ResponseEntity.ok(ApiResponseDto.success(results));
    }

    @Override
    @GetMapping("/autocomplete")
    public ResponseEntity<ApiResponseDto<List<String>>> autocompleteSearch(@RequestParam String q) {
        log.info("Getting autocomplete suggestions for query: {}", q);
        List<String> suggestions = subredditService.getAutocompleteSuggestions(q);
        return ResponseEntity.ok(ApiResponseDto.success(suggestions));
    }
}
