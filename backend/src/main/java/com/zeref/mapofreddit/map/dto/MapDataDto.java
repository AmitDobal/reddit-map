package com.zeref.mapofreddit.map.dto;

import com.zeref.mapofreddit.clustering.dto.ClusterDto;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Complete map data for visualization")
public class MapDataDto {

    @Schema(description = "Map nodes (subreddits)")
    private List<MapNodeDto> nodes;

    @Schema(description = "Map edges (similarities)")
    private List<MapEdgeDto> edges;

    @Schema(description = "Subreddit clusters")
    private List<ClusterDto> clusters;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Map node representing a subreddit")
    public static class MapNodeDto {
        @Schema(description = "Subreddit name", example = "programming")
        private String id;

        @Schema(description = "Display name", example = "programming")
        private String name;

        @Schema(description = "Number of subscribers", example = "4500000")
        private Integer subscribers;

        @Schema(description = "Number of active users", example = "25000")
        private Integer activeUsers;

        @Schema(description = "Cluster ID", example = "1")
        private Integer cluster;

        @Schema(description = "Position on the map")
        private MapPositionDto position;

        @Schema(description = "Node size for visualization", example = "25")
        private Integer size;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Map edge representing similarity between subreddits")
    public static class MapEdgeDto {
        @Schema(description = "Source subreddit", example = "programming")
        private String source;

        @Schema(description = "Target subreddit", example = "javascript")
        private String target;

        @Schema(description = "Similarity score", example = "0.85")
        private Float similarity;

        @Schema(description = "Edge weight", example = "0.85")
        private Float weight;

        @Schema(description = "Number of shared users", example = "15000")
        private Integer sharedUsers;
    }
}
