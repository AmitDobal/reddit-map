package com.zeref.mapofreddit.collection.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Data collection request")
public class CollectionRequestDto {

    @Min(value = 1, message = "Limit must be at least 1")
    @Max(value = 1000, message = "Limit cannot exceed 1000")
    @Schema(description = "Number of items to collect", example = "100", minimum = "1", maximum = "1000")
    private Integer limit = 100;

    @Schema(description = "Timeframe for collection", example = "day", allowableValues = { "hour", "day", "week",
            "month" })
    private String timeframe = "day";

    @Schema(description = "Start date for historical data collection", example = "2023-01-01T00:00:00")
    private LocalDateTime startDate;

    @Schema(description = "End date for historical data collection", example = "2023-12-31T23:59:59")
    private LocalDateTime endDate;

    @Schema(description = "Type of data to collect", example = "comments", allowableValues = { "comments", "posts",
            "subreddits" })
    private String dataType = "comments";

    @Schema(description = "Whether to include deleted content", example = "false")
    private Boolean includeDeleted = false;
}
