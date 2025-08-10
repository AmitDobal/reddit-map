package com.zeref.mapofreddit.similarity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Similarity edge between two subreddits")
public class SimilarityEdgeDto {

    @Schema(description = "Source subreddit name", example = "programming")
    private String source;

    @Schema(description = "Target subreddit name", example = "javascript")
    private String target;

    @Schema(description = "Jaccard similarity score", example = "0.85")
    private Float jaccardSimilarity;

    @Schema(description = "Cosine similarity score", example = "0.82")
    private Float cosineSimilarity;

    @Schema(description = "Number of shared users", example = "15000")
    private Integer sharedUsers;

    @Schema(description = "Total number of users across both subreddits", example = "17650")
    private Integer totalUsers;

    @Schema(description = "Weight for graph visualization", example = "0.85")
    private Float weight;
}
