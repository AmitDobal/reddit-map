package com.zeref.mapofreddit.similarity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Similarity matrix for subreddits")
public class SimilarityMatrixDto {

    @Schema(description = "List of subreddit names", example = "[\"programming\", \"javascript\", \"python\"]")
    private List<String> subreddits;

    @Schema(description = "Similarity matrix as nested map", example = "{\"programming\": {\"javascript\": 0.85, \"python\": 0.78}}")
    private Map<String, Map<String, Float>> matrix;
}
