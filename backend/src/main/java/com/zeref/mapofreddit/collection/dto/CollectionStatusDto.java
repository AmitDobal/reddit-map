package com.zeref.mapofreddit.collection.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Data collection status information")
public class CollectionStatusDto {

    @Schema(description = "Last Reddit API collection timestamp", example = "2024-01-15T10:30:00")
    private LocalDateTime lastRedditCollection;

    @Schema(description = "Last Pushshift API collection timestamp", example = "2024-01-15T02:00:00")
    private LocalDateTime lastPushshiftCollection;

    @Schema(description = "Total number of subreddits collected", example = "15000")
    private Integer totalSubreddits;

    @Schema(description = "Total number of comments collected", example = "50000000")
    private Integer totalComments;

    @Schema(description = "Collection status", example = "active", allowableValues = { "active", "paused", "stopped" })
    private String collectionStatus;

    @Schema(description = "Current collection progress percentage", example = "75.5")
    private Float progressPercentage;

    @Schema(description = "Estimated time to completion in minutes", example = "30")
    private Integer estimatedTimeToCompletion;
}
