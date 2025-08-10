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

import java.util.List;

@Tag(name = "Search", description = "Search and discovery APIs")
public interface SearchApiDocs {

    @Operation(summary = "Search subreddits", description = "Search for subreddits by name or description")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Search results found", content = @Content(schema = @Schema(implementation = ApiResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid search parameters"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    ResponseEntity<ApiResponseDto<Object>> searchSubreddits(
            @Parameter(description = "Search query", required = true) String q);

    @Operation(summary = "Autocomplete search", description = "Get autocomplete suggestions for subreddit names")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Suggestions found"),
            @ApiResponse(responseCode = "400", description = "Invalid query"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    ResponseEntity<ApiResponseDto<List<String>>> autocompleteSearch(
            @Parameter(description = "Partial search query", required = true) String q);
}
