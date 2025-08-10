package com.zeref.mapofreddit.subreddit.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Detailed subreddit information including stats and cluster data")
public class SubredditDetailsDto {

    @Schema(description = "Basic subreddit information")
    private SubredditDto subreddit;

    @Schema(description = "Subreddit statistics")
    private SubredditStatsDto stats;

    @Schema(description = "Cluster information")
    private ClusterDto cluster;
}
