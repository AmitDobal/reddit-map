package com.zeref.mapofreddit.map.service;

import com.zeref.mapofreddit.clustering.dto.ClusterDto;
import com.zeref.mapofreddit.clustering.service.ClusteringService;
import com.zeref.mapofreddit.map.dto.MapDataDto;
import com.zeref.mapofreddit.map.dto.MapPositionDto;
import com.zeref.mapofreddit.similarity.dto.SimilarityEdgeDto;
import com.zeref.mapofreddit.similarity.service.SimilarityService;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import com.zeref.mapofreddit.subreddit.repository.SubredditRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MapDataService {

    private final SubredditRepository subredditRepository;
    private final SimilarityService similarityService;
    private final ClusteringService clusteringService;
    private final PositionService positionService;

    /**
     * Generate complete map data for visualization
     */
    public MapDataDto generateFullMapData() {
        log.info("Generating full map data");

        // 1. Get all active subreddits
        List<SubredditEntity> subreddits = subredditRepository.findByIsActiveTrue();
        log.info("Found {} active subreddits", subreddits.size());

        if (subreddits.isEmpty()) {
            return MapDataDto.builder()
                    .nodes(new ArrayList<>())
                    .edges(new ArrayList<>())
                    .clusters(new ArrayList<>())
                    .build();
        }

        // 2. Calculate similarities
        List<SimilarityEdgeDto> similarities = similarityService.calculateSimilarities(subreddits);
        log.info("Calculated {} similarity edges", similarities.size());

        // 3. Perform clustering
        List<ClusterDto> clusters = clusteringService.clusterSubreddits(subreddits, similarities);
        log.info("Created {} clusters", clusters.size());

        // 4. Calculate positions
        Map<String, MapPositionDto> positions = positionService.calculatePositions(subreddits, similarities);
        log.info("Calculated positions for {} subreddits", positions.size());

        // 5. Build map nodes
        List<MapDataDto.MapNodeDto> nodes = buildMapNodes(subreddits, positions, clusters);

        // 6. Build map edges
        List<MapDataDto.MapEdgeDto> edges = buildMapEdges(similarities);

        return MapDataDto.builder()
                .nodes(nodes)
                .edges(edges)
                .clusters(clusters)
                .build();
    }

    /**
     * Generate map data for a specific subreddit and its related subreddits
     */
    public MapDataDto generateSubredditMapData(String subredditName, int limit, float minSimilarity) {
        log.info("Generating map data for subreddit: {} with limit: {} and min similarity: {}",
                subredditName, limit, minSimilarity);

        // 1. Get all subreddits
        List<SubredditEntity> allSubreddits = subredditRepository.findByIsActiveTrue();

        // 2. Get similar subreddits
        List<SimilarityEdgeDto> similarities = similarityService.getTopSimilarSubreddits(
                subredditName, allSubreddits, limit, minSimilarity);

        // 3. Get the subreddits involved
        Set<String> involvedSubreddits = new HashSet<>();
        involvedSubreddits.add(subredditName);
        for (SimilarityEdgeDto edge : similarities) {
            involvedSubreddits.add(edge.getTarget());
        }

        List<SubredditEntity> relevantSubreddits = allSubreddits.stream()
                .filter(sub -> involvedSubreddits.contains(sub.getName()))
                .collect(Collectors.toList());

        // 4. Calculate positions for relevant subreddits
        Map<String, MapPositionDto> positions = positionService.calculatePositions(relevantSubreddits, similarities);

        // 5. Create a simple cluster for the focus subreddit
        List<ClusterDto> clusters = createFocusCluster(subredditName, relevantSubreddits);

        // 6. Build map nodes
        List<MapDataDto.MapNodeDto> nodes = buildMapNodes(relevantSubreddits, positions, clusters);

        // 7. Build map edges
        List<MapDataDto.MapEdgeDto> edges = buildMapEdges(similarities);

        return MapDataDto.builder()
                .nodes(nodes)
                .edges(edges)
                .clusters(clusters)
                .build();
    }

    /**
     * Build map nodes from subreddits, positions, and clusters
     */
    private List<MapDataDto.MapNodeDto> buildMapNodes(List<SubredditEntity> subreddits,
            Map<String, MapPositionDto> positions,
            List<ClusterDto> clusters) {
        return subreddits.stream()
                .map(subreddit -> {
                    MapPositionDto position = positions.get(subreddit.getName());
                    Integer clusterId = findClusterId(subreddit.getName(), clusters);

                    return MapDataDto.MapNodeDto.builder()
                            .id(subreddit.getName())
                            .name(subreddit.getDisplayName())
                            .subscribers(subreddit.getSubscribers())
                            .activeUsers(subreddit.getActiveUsers())
                            .cluster(clusterId)
                            .position(position)
                            .size(calculateNodeSize(subreddit.getSubscribers()))
                            .build();
                })
                .collect(Collectors.toList());
    }

    /**
     * Build map edges from similarity edges
     */
    private List<MapDataDto.MapEdgeDto> buildMapEdges(List<SimilarityEdgeDto> similarities) {
        return similarities.stream()
                .map(edge -> MapDataDto.MapEdgeDto.builder()
                        .source(edge.getSource())
                        .target(edge.getTarget())
                        .similarity(edge.getJaccardSimilarity())
                        .weight(edge.getWeight())
                        .sharedUsers(edge.getSharedUsers())
                        .build())
                .collect(Collectors.toList());
    }

    /**
     * Find cluster ID for a subreddit
     */
    private Integer findClusterId(String subredditName, List<ClusterDto> clusters) {
        for (ClusterDto cluster : clusters) {
            if (cluster.getSubreddits().contains(subredditName)) {
                return cluster.getId();
            }
        }
        return 0; // Default cluster
    }

    /**
     * Calculate node size based on subscriber count
     */
    private Integer calculateNodeSize(Integer subscribers) {
        if (subscribers == null || subscribers == 0) {
            return 5;
        }

        // Logarithmic scaling for better visualization
        double logSize = Math.log10(subscribers) * 3;
        return Math.max(5, Math.min(50, (int) logSize));
    }

    /**
     * Create a focus cluster for a specific subreddit
     */
    private List<ClusterDto> createFocusCluster(String focusSubreddit, List<SubredditEntity> subreddits) {
        ClusterDto cluster = ClusterDto.builder()
                .id(1)
                .name("Related to " + focusSubreddit)
                .subreddits(subreddits.stream()
                        .map(SubredditEntity::getName)
                        .collect(Collectors.toList()))
                .size(subreddits.size())
                .totalSubscribers(subreddits.stream()
                        .mapToInt(SubredditEntity::getSubscribers)
                        .sum())
                .color("#3B82F6")
                .confidence(0.9f)
                .build();

        return List.of(cluster);
    }
}
