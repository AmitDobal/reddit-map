package com.zeref.mapofreddit.subreddit.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Related subreddit information with similarity metrics")
public class RelatedSubredditDto {

    @Schema(description = "Subreddit name", example = "javascript")
    private String name;

    @Schema(description = "Similarity score (0-1)", example = "0.85")
    private Float similarity;

    @Schema(description = "Number of shared users", example = "15000")
    private Integer sharedUsers;

    @Schema(description = "Map position coordinates")
    private PositionDto position;
}
