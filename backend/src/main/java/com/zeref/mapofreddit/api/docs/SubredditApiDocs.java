package com.zeref.mapofreddit.api.docs;

import com.zeref.mapofreddit.subreddit.dto.RelatedSubredditDto;
import com.zeref.mapofreddit.subreddit.dto.SubredditDetailsDto;
import com.zeref.mapofreddit.subreddit.dto.SubredditDto;
import com.zeref.mapofreddit.subreddit.dto.SubredditSimilarityDto;
import com.zeref.mapofreddit.common.dto.ApiResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;

import java.util.List;

@Tag(name = "Subreddit", description = "Subreddit management APIs")
public interface SubredditApiDocs {

        @Operation(summary = "Get subreddit details", description = "Retrieve detailed information about a specific subreddit")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Subreddit found", content = @Content(schema = @Schema(implementation = ApiResponseDto.class))),
                        @ApiResponse(responseCode = "404", description = "Subreddit not found"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        ResponseEntity<ApiResponseDto<SubredditDetailsDto>> getSubredditDetails(
                        @Parameter(description = "Subreddit name", required = true) String name);

        @Operation(summary = "Get related subreddits", description = "Find subreddits related to the specified subreddit")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Related subreddits found"),
                        @ApiResponse(responseCode = "404", description = "Subreddit not found"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        ResponseEntity<ApiResponseDto<List<RelatedSubredditDto>>> getRelatedSubreddits(
                        @Parameter(description = "Subreddit name", required = true) String name,
                        @Parameter(description = "Maximum number of results") Integer limit,
                        @Parameter(description = "Minimum similarity threshold") Float minSimilarity);

        @Operation(summary = "Get subreddit similarity", description = "Calculate similarity between two subreddits")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Similarity calculated"),
                        @ApiResponse(responseCode = "404", description = "Subreddit not found"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        ResponseEntity<ApiResponseDto<SubredditSimilarityDto>> getSubredditSimilarity(
                        @Parameter(description = "Source subreddit name", required = true) String name,
                        @Parameter(description = "Target subreddit name", required = true) String target);

        @Operation(summary = "Get all subreddits", description = "Retrieve paginated list of all subreddits")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Subreddits retrieved"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        ResponseEntity<ApiResponseDto<Page<SubredditDto>>> getAllSubreddits(
                        @Parameter(description = "Pagination parameters") Pageable pageable);
}
