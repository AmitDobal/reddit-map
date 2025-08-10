package com.zeref.mapofreddit.subreddit.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Similarity metrics between two subreddits")
public class SubredditSimilarityDto {

    @Schema(description = "Source subreddit name", example = "programming")
    private String source;

    @Schema(description = "Target subreddit name", example = "javascript")
    private String target;

    @Schema(description = "Jaccard similarity score (0-1)", example = "0.85")
    private Float jaccardSimilarity;

    @Schema(description = "Cosine similarity score (0-1)", example = "0.82")
    private Float cosineSimilarity;

    @Schema(description = "Number of shared users", example = "15000")
    private Integer sharedUsers;

    @Schema(description = "Total number of users", example = "17650")
    private Integer totalUsers;

    @Schema(description = "Relationship strength category", example = "strong", allowableValues = { "weak", "moderate",
            "strong" })
    private String relationshipStrength;
}
