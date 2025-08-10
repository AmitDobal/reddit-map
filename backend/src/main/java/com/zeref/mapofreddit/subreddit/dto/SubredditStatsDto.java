package com.zeref.mapofreddit.subreddit.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Subreddit statistics")
public class SubredditStatsDto {

    @Schema(description = "Total number of posts", example = "500000")
    private Integer totalPosts;

    @Schema(description = "Total number of comments", example = "5000000")
    private Integer totalComments;

    @Schema(description = "Number of unique users", example = "1000000")
    private Integer uniqueUsers;

    @Schema(description = "Average score of posts/comments", example = "15.5")
    private Float avgScore;

    @Schema(description = "Growth rate percentage", example = "0.05")
    private Float growthRate;
}
