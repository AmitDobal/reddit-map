package com.zeref.mapofreddit.subreddit.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Map position coordinates")
public class PositionDto {

    @Schema(description = "X coordinate", example = "120.5")
    private Float x;

    @Schema(description = "Y coordinate", example = "180.3")
    private Float y;
}
