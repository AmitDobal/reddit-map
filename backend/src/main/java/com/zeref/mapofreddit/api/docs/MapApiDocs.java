package com.zeref.mapofreddit.api.docs;

import com.zeref.mapofreddit.common.dto.ApiResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "Map", description = "Map data and visualization APIs")
public interface MapApiDocs {

        @Operation(summary = "Get full map data", description = "Retrieve complete map data including subreddits, clusters, and similarities")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Map data retrieved", content = @Content(schema = @Schema(implementation = ApiResponseDto.class))),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        ResponseEntity<ApiResponseDto<Object>> getFullMapData();

        @Operation(summary = "Get subreddit clusters", description = "Retrieve all subreddit clusters and their information")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Clusters retrieved"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        ResponseEntity<ApiResponseDto<Object>> getSubredditClusters();

        @Operation(summary = "Get map positions", description = "Retrieve map positioning data for all subreddits")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Positions retrieved"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        ResponseEntity<ApiResponseDto<Object>> getMapPositions();

        @Operation(summary = "Get trending subreddits", description = "Retrieve trending subreddits for map highlighting")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Trending data retrieved"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        ResponseEntity<ApiResponseDto<Object>> getTrendingSubreddits();
}
