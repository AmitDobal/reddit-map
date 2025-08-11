package com.zeref.mapofreddit.map.service;

import com.zeref.mapofreddit.clustering.dto.ClusterDto;
import com.zeref.mapofreddit.clustering.entity.SubredditClusterEntity;
import com.zeref.mapofreddit.clustering.entity.SubredditSimilarityEntity;
import com.zeref.mapofreddit.clustering.repository.SubredditClusterRepository;
import com.zeref.mapofreddit.clustering.repository.SubredditSimilarityRepository;
import com.zeref.mapofreddit.clustering.service.ClusteringService;
import com.zeref.mapofreddit.collection.service.ComprehensiveDataCollectionService;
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
import java.util.Arrays;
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
        private final ComprehensiveDataCollectionService comprehensiveCollectionService;

        /**
         * Generate complete map data for visualization with caching
         */
        // @Cacheable("full-map-data")
        public MapDataDto generateFullMapData() {
                log.info("Generating full map data (cached)");

                // 1. Get all active subreddits
                List<SubredditEntity> subreddits = subredditRepository.findByIsActiveTrue();
                log.info("Found {} active subreddits", subreddits.size());

                if (subreddits.isEmpty()) {
                        log.info("No subreddits found in database, returning mock data for testing");
                        return generateMockMapData();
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

                // 1. Check if subreddit exists and has user data for network visualization
                SubredditEntity targetSubreddit = subredditRepository.findByName(subredditName).orElse(null);

                if (targetSubreddit == null) {
                        log.warn("Subreddit not found: {}", subredditName);
                        return generateEmptyMapData(subredditName);
                }

                // 2. Check if subreddit has user data for similarity calculations
                long userActivityCount = subredditRepository.countUserSubredditActivityBySubreddit(targetSubreddit);

                if (userActivityCount == 0) {
                        log.info("Subreddit {} has no user data, triggering comprehensive collection", subredditName);

                        // Trigger comprehensive collection for network visualization
                        try {
                                comprehensiveCollectionService.collectSubredditData(subredditName);

                                // Re-check user activity after collection
                                userActivityCount = subredditRepository
                                                .countUserSubredditActivityBySubreddit(targetSubreddit);
                                log.info("After collection, subreddit {} has {} user activities", subredditName,
                                                userActivityCount);

                                // If still no data, return empty map
                                if (userActivityCount == 0) {
                                        log.warn("No user data available for subreddit {} after collection",
                                                        subredditName);
                                        return generateEmptyMapData(subredditName);
                                }

                                // Calculate and save similarities for the new subreddit
                                log.info("Calculating similarities for newly collected subreddit: {}", subredditName);
                                try {
                                        // Get all subreddits with user activity for similarity calculation
                                        List<SubredditEntity> allSubreddits = subredditRepository.findByIsActiveTrue();
                                        List<SubredditEntity> subredditsForSimilarity = allSubreddits.stream()
                                                        .filter(sub -> sub.getName().equals(subredditName) ||
                                                                        subredditRepository
                                                                                        .countUserSubredditActivityBySubreddit(
                                                                                                        sub) > 0)
                                                        .collect(Collectors.toList());

                                        if (subredditsForSimilarity.size() > 1) {
                                                log.info("Calculating similarities for {} subreddits including new subreddit: {}",
                                                                subredditsForSimilarity.size(), subredditName);

                                                // Calculate and save similarities
                                                List<SimilarityEdgeDto> newSimilarities = similarityService
                                                                .calculateSimilarities(subredditsForSimilarity);
                                                similarityService.saveSimilaritiesToDatabase(newSimilarities);

                                                log.info("Saved {} similarity relationships for subreddit: {}",
                                                                newSimilarities.size(), subredditName);
                                        } else {
                                                log.warn("Not enough subreddits with user data for similarity calculation");
                                        }
                                } catch (Exception e) {
                                        log.warn("Failed to calculate similarities for subreddit: {}", subredditName,
                                                        e);
                                }
                        } catch (Exception e) {
                                log.error("Failed to collect comprehensive data for subreddit: {}", subredditName, e);
                                return generateEmptyMapData(subredditName);
                        }
                }

                // 3. Get all subreddits
                List<SubredditEntity> allSubreddits = subredditRepository.findByIsActiveTrue();

                // 4. Get similar subreddits
                List<SimilarityEdgeDto> similarities = similarityService.getTopSimilarSubreddits(
                                subredditName, allSubreddits, limit, minSimilarity);

                // 5. Get the subreddits involved
                Set<String> involvedSubreddits = new HashSet<>();
                involvedSubreddits.add(subredditName);
                for (SimilarityEdgeDto edge : similarities) {
                        involvedSubreddits.add(edge.getTarget());
                }

                List<SubredditEntity> relevantSubreddits = allSubreddits.stream()
                                .filter(sub -> involvedSubreddits.contains(sub.getName()))
                                .collect(Collectors.toList());

                // 6. Calculate positions for relevant subreddits
                Map<String, MapPositionDto> positions = positionService.calculatePositions(relevantSubreddits,
                                similarities);

                // 7. Create a simple cluster for the focus subreddit
                List<ClusterDto> clusters = createFocusCluster(subredditName, relevantSubreddits);

                // 8. Build map nodes
                List<MapDataDto.MapNodeDto> nodes = buildMapNodes(relevantSubreddits, positions, clusters);

                // 9. Build map edges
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
                                .toList();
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
                                .toList();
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
                List<SubredditSimilarityEntity> dbSimilarities = similarityRepository
                                .findAllSimilaritiesAboveThreshold(0.001f);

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

                                        // Calculate total subscribers for this cluster
                                        int totalSubscribers = clusterEntities.stream()
                                                        .mapToInt(entity -> entity.getSubreddit()
                                                                        .getSubscribers() != null ? entity
                                                                                        .getSubreddit().getSubscribers()
                                                                                        : 0)
                                                        .sum();

                                        // Generate color for this cluster
                                        String color = generateClusterColor(entry.getKey());

                                        return ClusterDto.builder()
                                                        .id(entry.getKey())
                                                        .name(first.getClusterName())
                                                        .subreddits(clusterEntities.stream()
                                                                        .map(entity -> entity.getSubreddit().getName())
                                                                        .collect(Collectors.toList()))
                                                        .size(clusterEntities.size())
                                                        .totalSubscribers(totalSubscribers)
                                                        .color(color)
                                                        .confidence(first.getConfidenceScore())
                                                        .build();
                                })
                                .collect(Collectors.toList());
        }

        /**
         * Generate a color for a cluster
         */
        private String generateClusterColor(int clusterId) {
                String[] colors = {
                                "#3B82F6", // Blue
                                "#10B981", // Green
                                "#F59E0B", // Yellow
                                "#EF4444", // Red
                                "#8B5CF6", // Purple
                                "#06B6D4", // Cyan
                                "#F97316", // Orange
                                "#84CC16", // Lime
                                "#EC4899", // Pink
                                "#6B7280" // Gray
                };

                return colors[clusterId % colors.length];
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
                                                .orElseThrow(() -> new RuntimeException(
                                                                "Subreddit not found: " + subredditName));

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
                                        .orElseThrow(() -> new RuntimeException(
                                                        "Subreddit not found: " + subredditName));

                        SubredditPositionEntity entity = new SubredditPositionEntity();
                        entity.setSubreddit(subreddit);
                        entity.setXCoordinate(position.getX());
                        entity.setYCoordinate(position.getY());
                        entity.setZCoordinate(0.0f); // 2D for now
                        entity.setClusterId(0); // Will be updated when clusters are saved

                        positionRepository.save(entity);
                }
        }

        /**
         * Generate mock map data for testing when database is empty
         */
        private MapDataDto generateMockMapData() {
                log.info("Generating mock map data for testing");

                // Create mock nodes
                List<MapDataDto.MapNodeDto> nodes = Arrays.asList(
                                MapDataDto.MapNodeDto.builder()
                                                .id("programming")
                                                .name("programming")
                                                .subscribers(4500000)
                                                .activeUsers(25000)
                                                .cluster(1)
                                                .position(MapPositionDto.builder().x(100.0f).y(100.0f).build())
                                                .size(25)
                                                .build(),
                                MapDataDto.MapNodeDto.builder()
                                                .id("javascript")
                                                .name("javascript")
                                                .subscribers(3200000)
                                                .activeUsers(18000)
                                                .cluster(1)
                                                .position(MapPositionDto.builder().x(200.0f).y(150.0f).build())
                                                .size(22)
                                                .build(),
                                MapDataDto.MapNodeDto.builder()
                                                .id("python")
                                                .name("python")
                                                .subscribers(2800000)
                                                .activeUsers(15000)
                                                .cluster(1)
                                                .position(MapPositionDto.builder().x(150.0f).y(200.0f).build())
                                                .size(20)
                                                .build(),
                                MapDataDto.MapNodeDto.builder()
                                                .id("gaming")
                                                .name("gaming")
                                                .subscribers(3800000)
                                                .activeUsers(22000)
                                                .cluster(2)
                                                .position(MapPositionDto.builder().x(300.0f).y(100.0f).build())
                                                .size(24)
                                                .build(),
                                MapDataDto.MapNodeDto.builder()
                                                .id("movies")
                                                .name("movies")
                                                .subscribers(2500000)
                                                .activeUsers(12000)
                                                .cluster(2)
                                                .position(MapPositionDto.builder().x(350.0f).y(150.0f).build())
                                                .size(18)
                                                .build());

                // Create mock edges
                List<MapDataDto.MapEdgeDto> edges = Arrays.asList(
                                MapDataDto.MapEdgeDto.builder()
                                                .source("programming")
                                                .target("javascript")
                                                .similarity(0.85f)
                                                .weight(0.85f)
                                                .sharedUsers(15000)
                                                .build(),
                                MapDataDto.MapEdgeDto.builder()
                                                .source("programming")
                                                .target("python")
                                                .similarity(0.78f)
                                                .weight(0.78f)
                                                .sharedUsers(12000)
                                                .build(),
                                MapDataDto.MapEdgeDto.builder()
                                                .source("javascript")
                                                .target("python")
                                                .similarity(0.72f)
                                                .weight(0.72f)
                                                .sharedUsers(9000)
                                                .build(),
                                MapDataDto.MapEdgeDto.builder()
                                                .source("gaming")
                                                .target("movies")
                                                .similarity(0.65f)
                                                .weight(0.65f)
                                                .sharedUsers(8000)
                                                .build());

                // Create mock clusters
                List<ClusterDto> clusters = Arrays.asList(
                                ClusterDto.builder()
                                                .id(1)
                                                .name("Technology")
                                                .subreddits(Arrays.asList("programming", "javascript", "python"))
                                                .size(3)
                                                .totalSubscribers(10500000)
                                                .color("#3b82f6")
                                                .confidence(0.95f)
                                                .build(),
                                ClusterDto.builder()
                                                .id(2)
                                                .name("Entertainment")
                                                .subreddits(Arrays.asList("gaming", "movies"))
                                                .size(2)
                                                .totalSubscribers(6300000)
                                                .color("#10b981")
                                                .confidence(0.92f)
                                                .build());

                return MapDataDto.builder()
                                .nodes(nodes)
                                .edges(edges)
                                .clusters(clusters)
                                .build();
        }

        /**
         * Generate empty map data for subreddits without user activity
         */
        private MapDataDto generateEmptyMapData(String subredditName) {
                log.info("Generating empty map data for subreddit: {}", subredditName);

                // Create a single node for the subreddit
                List<MapDataDto.MapNodeDto> nodes = Arrays.asList(
                                MapDataDto.MapNodeDto.builder()
                                                .id(subredditName)
                                                .name(subredditName)
                                                .subscribers(0)
                                                .activeUsers(0)
                                                .cluster(1)
                                                .position(MapPositionDto.builder().x(0.0f).y(0.0f).build())
                                                .size(10)
                                                .build());

                // Create a single cluster
                List<ClusterDto> clusters = Arrays.asList(
                                ClusterDto.builder()
                                                .id(1)
                                                .name("No Data Available")
                                                .subreddits(Arrays.asList(subredditName))
                                                .size(1)
                                                .totalSubscribers(0)
                                                .color("#6b7280")
                                                .confidence(0.0f)
                                                .build());

                return MapDataDto.builder()
                                .nodes(nodes)
                                .edges(new ArrayList<>())
                                .clusters(clusters)
                                .build();
        }
}
