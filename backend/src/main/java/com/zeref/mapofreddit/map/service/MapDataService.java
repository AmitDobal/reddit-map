package com.zeref.mapofreddit.map.service;

import com.zeref.mapofreddit.clustering.dto.ClusterDto;
import com.zeref.mapofreddit.clustering.entity.SubredditClusterEntity;
import com.zeref.mapofreddit.clustering.entity.SubredditSimilarityEntity;
import com.zeref.mapofreddit.clustering.repository.SubredditClusterRepository;
import com.zeref.mapofreddit.clustering.repository.SubredditSimilarityRepository;
import com.zeref.mapofreddit.clustering.service.ClusteringService;
import com.zeref.mapofreddit.map.dto.MapDataDto;
import com.zeref.mapofreddit.map.dto.MapPositionDto;
import com.zeref.mapofreddit.map.entity.SubredditPositionEntity;
import com.zeref.mapofreddit.map.repository.SubredditPositionRepository;
import com.zeref.mapofreddit.similarity.dto.SimilarityEdgeDto;
import com.zeref.mapofreddit.similarity.service.SimilarityService;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import com.zeref.mapofreddit.subreddit.repository.SubredditRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    private final SubredditSimilarityRepository similarityRepository;
    private final SubredditClusterRepository clusterRepository;
    private final SubredditPositionRepository positionRepository;

    /**
     * Generate complete map data for visualization with caching
     */
    @Cacheable("full-map-data")
    public MapDataDto generateFullMapData() {
        log.info("Generating full map data (cached)");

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

        // 2. Get similarities from database (or calculate if not available)
        List<SimilarityEdgeDto> similarities = getSimilaritiesWithFallback(subreddits);
        log.info("Retrieved {} similarity edges", similarities.size());

        // 3. Get clusters from database (or calculate if not available)
        List<ClusterDto> clusters = getClustersWithFallback(subreddits, similarities);
        log.info("Retrieved {} clusters", clusters.size());

        // 4. Get positions from database (or calculate if not available)
        Map<String, MapPositionDto> positions = getPositionsWithFallback(subreddits, similarities);
        log.info("Retrieved positions for {} subreddits", positions.size());

        // 5. Build response
        List<MapDataDto.MapNodeDto> nodes = buildMapNodes(subreddits, positions, clusters);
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

    /**
     * Get similarities with fallback to calculation
     */
    private List<SimilarityEdgeDto> getSimilaritiesWithFallback(List<SubredditEntity> subreddits) {
        // Try to get from database first
        List<SubredditSimilarityEntity> dbSimilarities = similarityRepository.findAllSimilaritiesAboveThreshold(0.001f);

        if (!dbSimilarities.isEmpty()) {
            log.info("Using {} similarities from database", dbSimilarities.size());
            return dbSimilarities.stream()
                    .map(this::convertSimilarityToDto)
                    .toList();
        }

        // Calculate if not in database
        log.info("No similarities in database, calculating...");
        List<SimilarityEdgeDto> calculated = similarityService.calculateSimilarities(subreddits);

        // Save to database for future use
        similarityService.saveSimilaritiesToDatabase(calculated);

        return calculated;
    }

    /**
     * Get clusters with fallback to calculation
     */
    private List<ClusterDto> getClustersWithFallback(List<SubredditEntity> subreddits,
            List<SimilarityEdgeDto> similarities) {
        // Try to get from database first
        List<SubredditClusterEntity> dbClusters = clusterRepository.findAll();

        if (!dbClusters.isEmpty()) {
            log.info("Using {} clusters from database", dbClusters.size());
            return convertClustersFromDatabase(dbClusters);
        }

        // Calculate if not in database
        log.info("No clusters in database, calculating...");
        List<ClusterDto> calculated = clusteringService.clusterSubreddits(subreddits, similarities);

        // Save to database for future use
        saveClustersToDatabase(calculated);

        return calculated;
    }

    /**
     * Get positions with fallback to calculation
     */
    private Map<String, MapPositionDto> getPositionsWithFallback(List<SubredditEntity> subreddits,
            List<SimilarityEdgeDto> similarities) {
        // Try to get from database first
        List<SubredditPositionEntity> dbPositions = positionRepository.findAll();

        if (!dbPositions.isEmpty()) {
            log.info("Using {} positions from database", dbPositions.size());
            return convertPositionsFromDatabase(dbPositions);
        }

        // Calculate if not in database
        log.info("No positions in database, calculating...");
        Map<String, MapPositionDto> calculated = positionService.calculatePositions(subreddits, similarities);

        // Save to database for future use
        savePositionsToDatabase(calculated);

        return calculated;
    }

    /**
     * Convert similarity entity to DTO
     */
    private SimilarityEdgeDto convertSimilarityToDto(SubredditSimilarityEntity entity) {
        return SimilarityEdgeDto.builder()
                .source(entity.getSubredditA().getName())
                .target(entity.getSubredditB().getName())
                .jaccardSimilarity(entity.getJaccardSimilarity())
                .cosineSimilarity(entity.getCosineSimilarity())
                .sharedUsers(entity.getSharedUsers())
                .totalUsers(entity.getTotalUsers())
                .weight(Math.max(entity.getJaccardSimilarity(), entity.getCosineSimilarity()))
                .build();
    }

    /**
     * Convert clusters from database entities
     */
    private List<ClusterDto> convertClustersFromDatabase(List<SubredditClusterEntity> entities) {
        Map<Integer, List<SubredditClusterEntity>> clusterGroups = entities.stream()
                .collect(Collectors.groupingBy(SubredditClusterEntity::getClusterId));

        return clusterGroups.entrySet().stream()
                .map(entry -> {
                    List<SubredditClusterEntity> clusterEntities = entry.getValue();
                    SubredditClusterEntity first = clusterEntities.get(0);

                    return ClusterDto.builder()
                            .id(entry.getKey())
                            .name(first.getClusterName())
                            .subreddits(clusterEntities.stream()
                                    .map(entity -> entity.getSubreddit().getName())
                                    .collect(Collectors.toList()))
                            .size(clusterEntities.size())
                            .confidence(first.getConfidenceScore())
                            .build();
                })
                .collect(Collectors.toList());
    }

    /**
     * Convert positions from database entities
     */
    private Map<String, MapPositionDto> convertPositionsFromDatabase(List<SubredditPositionEntity> entities) {
        return entities.stream()
                .collect(Collectors.toMap(
                        entity -> entity.getSubreddit().getName(),
                        entity -> MapPositionDto.builder()
                                .x(entity.getXCoordinate())
                                .y(entity.getYCoordinate())
                                .build()));
    }

    /**
     * Save clusters to database
     */
    @Transactional
    private void saveClustersToDatabase(List<ClusterDto> clusters) {
        log.info("Saving {} clusters to database", clusters.size());

        for (ClusterDto cluster : clusters) {
            for (String subredditName : cluster.getSubreddits()) {
                SubredditEntity subreddit = subredditRepository.findByName(subredditName)
                        .orElseThrow(() -> new RuntimeException("Subreddit not found: " + subredditName));

                SubredditClusterEntity entity = new SubredditClusterEntity();
                entity.setClusterId(cluster.getId());
                entity.setSubreddit(subreddit);
                entity.setClusterName(cluster.getName());
                entity.setClusterDescription("Auto-generated cluster");
                entity.setConfidenceScore(cluster.getConfidence());

                clusterRepository.save(entity);
            }
        }
    }

    /**
     * Save positions to database
     */
    @Transactional
    private void savePositionsToDatabase(Map<String, MapPositionDto> positions) {
        log.info("Saving {} positions to database", positions.size());

        for (Map.Entry<String, MapPositionDto> entry : positions.entrySet()) {
            String subredditName = entry.getKey();
            MapPositionDto position = entry.getValue();

            SubredditEntity subreddit = subredditRepository.findByName(subredditName)
                    .orElseThrow(() -> new RuntimeException("Subreddit not found: " + subredditName));

            SubredditPositionEntity entity = new SubredditPositionEntity();
            entity.setSubreddit(subreddit);
            entity.setXCoordinate(position.getX());
            entity.setYCoordinate(position.getY());
            entity.setZCoordinate(0.0f); // 2D for now
            entity.setClusterId(0); // Will be updated when clusters are saved

            positionRepository.save(entity);
        }
    }
}
