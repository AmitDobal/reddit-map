package com.zeref.mapofreddit.subreddit.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Map position coordinates")
public class PositionDto {

    @Schema(description = "X coordinate", example = "120.5")
    private Float x;

    @Schema(description = "Y coordinate", example = "180.3")
    private Float y;
}
