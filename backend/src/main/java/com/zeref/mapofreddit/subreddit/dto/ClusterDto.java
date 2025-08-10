package com.zeref.mapofreddit.subreddit.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Cluster information")
public class ClusterDto {

    @Schema(description = "Cluster identifier", example = "1")
    private Integer id;

    @Schema(description = "Cluster name", example = "Programming & Development")
    private String name;

    @Schema(description = "Confidence score for cluster assignment", example = "0.95")
    private Float confidence;
}
