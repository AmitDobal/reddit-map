package com.zeref.mapofreddit.subreddit.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Subreddit data transfer object")
public class SubredditDto {

    @Schema(description = "Unique identifier", example = "1")
    private Long id;

    @NotBlank(message = "Subreddit name is required")
    @Size(min = 1, max = 100, message = "Subreddit name must be between 1 and 100 characters")
    @Schema(description = "Subreddit name (unique identifier)", example = "programming", required = true)
    private String name;

    @Size(max = 100, message = "Display name must not exceed 100 characters")
    @Schema(description = "Display name for the subreddit", example = "Programming")
    private String displayName;

    @Size(max = 5000, message = "Description must not exceed 5000 characters")
    @Schema(description = "Subreddit description", example = "Computer Programming - A place for all things programming related")
    private String description;

    @PositiveOrZero(message = "Subscribers count must be non-negative")
    @Schema(description = "Number of subscribers", example = "4500000")
    private Integer subscribers;

    @PositiveOrZero(message = "Active users count must be non-negative")
    @Schema(description = "Number of active users", example = "25000")
    private Integer activeUsers;

    @Schema(description = "Creation timestamp", example = "2008-01-25T00:00:00")
    private LocalDateTime createdUtc;

    @Schema(description = "Last update timestamp", example = "2024-01-15T10:30:00")
    private LocalDateTime lastUpdated;

    @NotNull(message = "Active status is required")
    @Schema(description = "Whether the subreddit is active", example = "true", required = true)
    private Boolean isActive;
}
