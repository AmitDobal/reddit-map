package com.zeref.mapofreddit.api.docs;

import com.zeref.mapofreddit.common.dto.ApiResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "Analytics", description = "Analytics and statistics APIs")
public interface AnalyticsApiDocs {

        @Operation(summary = "Get trending communities", description = "Retrieve trending communities for a specific period")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Trending data retrieved", content = @Content(schema = @Schema(implementation = ApiResponseDto.class))),
                        @ApiResponse(responseCode = "400", description = "Invalid parameters"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        ResponseEntity<ApiResponseDto<Object>> getTrendingCommunities(
                        @Parameter(description = "Time period (day, week, month)") String period,
                        @Parameter(description = "Maximum number of results") Integer limit);

        @Operation(summary = "Get community growth", description = "Retrieve growth data for a specific subreddit")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Growth data retrieved"),
                        @ApiResponse(responseCode = "404", description = "Subreddit not found"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        ResponseEntity<ApiResponseDto<Object>> getCommunityGrowth(
                        @Parameter(description = "Subreddit name", required = true) String subreddit,
                        @Parameter(description = "Time period (day, week, month)") String period);

        @Operation(summary = "Get user patterns", description = "Retrieve user activity patterns for a subreddit")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Patterns retrieved"),
                        @ApiResponse(responseCode = "404", description = "Subreddit not found"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        ResponseEntity<ApiResponseDto<Object>> getUserPatterns(
                        @Parameter(description = "Subreddit name", required = true) String subreddit);
}
