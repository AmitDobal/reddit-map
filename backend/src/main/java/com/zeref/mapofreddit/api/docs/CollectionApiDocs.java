package com.zeref.mapofreddit.api.docs;

import com.zeref.mapofreddit.collection.dto.CollectionRequestDto;
import com.zeref.mapofreddit.collection.dto.CollectionResponseDto;
import com.zeref.mapofreddit.collection.dto.CollectionStatusDto;
import com.zeref.mapofreddit.common.dto.ApiResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "Data Collection", description = "Data collection from external APIs")
public interface CollectionApiDocs {

        @Operation(summary = "Collect Reddit subreddits", description = "Collect subreddit data from Reddit API")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Data collection completed", content = @Content(schema = @Schema(implementation = ApiResponseDto.class))),
                        @ApiResponse(responseCode = "429", description = "Rate limit exceeded"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        ResponseEntity<ApiResponseDto<CollectionResponseDto>> collectRedditSubreddits();

        @Operation(summary = "Collect subreddit comments", description = "Collect comments from a specific subreddit")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Comments collected"),
                        @ApiResponse(responseCode = "404", description = "Subreddit not found"),
                        @ApiResponse(responseCode = "429", description = "Rate limit exceeded"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        ResponseEntity<ApiResponseDto<CollectionResponseDto>> collectSubredditComments(
                        @Parameter(description = "Subreddit name", required = true) String subreddit,
                        @Parameter(description = "Collection request body") CollectionRequestDto requestBody);

        @Operation(summary = "Collect historical data", description = "Collect historical data from Pushshift API")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Historical data collected"),
                        @ApiResponse(responseCode = "404", description = "Subreddit not found"),
                        @ApiResponse(responseCode = "429", description = "Rate limit exceeded"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        ResponseEntity<ApiResponseDto<CollectionResponseDto>> collectHistoricalData(
                        @Parameter(description = "Subreddit name", required = true) String subreddit,
                        @Parameter(description = "Historical data request body") CollectionRequestDto requestBody);

        @Operation(summary = "Get collection status", description = "Get the current status of data collection")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Status retrieved"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        ResponseEntity<ApiResponseDto<CollectionStatusDto>> getCollectionStatus();
}
