package com.zeref.mapofreddit.collection.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Data collection response")
public class CollectionResponseDto {

    @Schema(description = "Subreddit name", example = "programming")
    private String subreddit;

    @Schema(description = "Number of records collected", example = "100")
    private Integer recordsCollected;

    @Schema(description = "Number of users found", example = "85")
    private Integer usersFound;

    @Schema(description = "Processing time in seconds", example = "2.5")
    private String processingTime;

    @Schema(description = "Collection status", example = "completed", allowableValues = { "in_progress", "completed",
            "failed" })
    private String status;

    @Schema(description = "Collection timestamp", example = "2024-01-15T10:30:00")
    private LocalDateTime collectedAt;

    @Schema(description = "Error message if collection failed")
    private String errorMessage;

    @Schema(description = "Raw collected data (comments, posts, users)")
    private Map<String, Object> rawData;
}
