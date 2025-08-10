package com.zeref.mapofreddit.clustering.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Subreddit cluster information")
public class ClusterDto {

    @Schema(description = "Cluster identifier", example = "1")
    private Integer id;

    @Schema(description = "Cluster name", example = "Programming & Development")
    private String name;

    @Schema(description = "List of subreddit names in this cluster", example = "[\"programming\", \"javascript\", \"python\"]")
    private List<String> subreddits;

    @Schema(description = "Number of subreddits in this cluster", example = "15")
    private Integer size;

    @Schema(description = "Total subscribers across all subreddits in cluster", example = "5000000")
    private Integer totalSubscribers;

    @Schema(description = "Cluster color for visualization", example = "#3B82F6")
    private String color;

    @Schema(description = "Confidence score for cluster quality", example = "0.85")
    private Float confidence;
}
