package com.zeref.mapofreddit.map.service;

import com.zeref.mapofreddit.map.dto.MapPositionDto;
import com.zeref.mapofreddit.similarity.dto.SimilarityEdgeDto;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
public class PositionService {

    private static final int MAX_ITERATIONS = 100;
    private static final double COOLING_FACTOR = 0.95;
    private static final double INITIAL_TEMPERATURE = 100.0;
    private static final double MIN_DISTANCE = 50.0;
    private static final double REPULSION_FORCE = 1000.0;
    private static final double ATTRACTION_FORCE = 0.1;

    /**
     * Calculate positions for subreddits using force-directed layout
     */
    public Map<String, MapPositionDto> calculatePositions(List<SubredditEntity> subreddits,
            List<SimilarityEdgeDto> similarities) {
        log.info("Calculating positions for {} subreddits", subreddits.size());

        if (subreddits.isEmpty()) {
            return new HashMap<>();
        }

        // Initialize positions randomly
        Map<String, MapPositionDto> positions = initializePositions(subreddits);

        // Create adjacency map
        Map<String, Set<String>> adjacencyMap = createAdjacencyMap(similarities);

        // Run force-directed layout
        positions = runForceDirectedLayout(positions, adjacencyMap, similarities);

        log.info("Position calculation completed");
        return positions;
    }

    /**
     * Initialize random positions for all subreddits
     */
    private Map<String, MapPositionDto> initializePositions(List<SubredditEntity> subreddits) {
        Map<String, MapPositionDto> positions = new HashMap<>();
        Random random = new Random(42); // Deterministic for consistent results

        for (SubredditEntity subreddit : subreddits) {
            double x = random.nextDouble() * 800; // Canvas width
            double y = random.nextDouble() * 600; // Canvas height

            positions.put(subreddit.getName(), MapPositionDto.builder()
                    .x((float) x)
                    .y((float) y)
                    .build());
        }

        return positions;
    }

    /**
     * Create adjacency map from similarity edges
     */
    private Map<String, Set<String>> createAdjacencyMap(List<SimilarityEdgeDto> similarities) {
        Map<String, Set<String>> adjacencyMap = new HashMap<>();

        for (SimilarityEdgeDto edge : similarities) {
            adjacencyMap.computeIfAbsent(edge.getSource(), k -> new HashSet<>()).add(edge.getTarget());
            adjacencyMap.computeIfAbsent(edge.getTarget(), k -> new HashSet<>()).add(edge.getSource());
        }

        return adjacencyMap;
    }

    /**
     * Run force-directed layout algorithm
     */
    private Map<String, MapPositionDto> runForceDirectedLayout(Map<String, MapPositionDto> positions,
            Map<String, Set<String>> adjacencyMap,
            List<SimilarityEdgeDto> similarities) {

        double temperature = INITIAL_TEMPERATURE;

        for (int iteration = 0; iteration < MAX_ITERATIONS; iteration++) {
            Map<String, MapPositionDto> newPositions = new HashMap<>();

            // Calculate forces for each node
            for (String node : positions.keySet()) {
                MapPositionDto currentPos = positions.get(node);
                double fx = 0.0, fy = 0.0;

                // Repulsive forces from all other nodes
                for (String other : positions.keySet()) {
                    if (!node.equals(other)) {
                        MapPositionDto otherPos = positions.get(other);
                        double dx = currentPos.getX() - otherPos.getX();
                        double dy = currentPos.getY() - otherPos.getY();
                        double distance = Math.sqrt(dx * dx + dy * dy);

                        if (distance > 0) {
                            double force = REPULSION_FORCE / (distance * distance);
                            fx += force * dx / distance;
                            fy += force * dy / distance;
                        }
                    }
                }

                // Attractive forces from connected nodes
                Set<String> neighbors = adjacencyMap.getOrDefault(node, new HashSet<>());
                for (String neighbor : neighbors) {
                    MapPositionDto neighborPos = positions.get(neighbor);
                    double dx = neighborPos.getX() - currentPos.getX();
                    double dy = neighborPos.getY() - currentPos.getY();
                    double distance = Math.sqrt(dx * dx + dy * dy);

                    if (distance > 0) {
                        double edgeWeight = getEdgeWeight(node, neighbor, similarities);
                        double force = ATTRACTION_FORCE * distance * edgeWeight;
                        fx += force * dx / distance;
                        fy += force * dy / distance;
                    }
                }

                // Apply temperature-based movement
                double movement = Math.min(temperature, Math.sqrt(fx * fx + fy * fy));
                if (movement > 0) {
                    fx = fx / Math.sqrt(fx * fx + fy * fy) * movement;
                    fy = fy / Math.sqrt(fx * fx + fy * fy) * movement;
                }

                // Update position
                double newX = currentPos.getX() + fx;
                double newY = currentPos.getY() + fy;

                // Keep within bounds
                newX = Math.max(0, Math.min(800, newX));
                newY = Math.max(0, Math.min(600, newY));

                newPositions.put(node, MapPositionDto.builder()
                        .x((float) newX)
                        .y((float) newY)
                        .build());
            }

            positions = newPositions;
            temperature *= COOLING_FACTOR;
        }

        return positions;
    }

    /**
     * Get edge weight between two nodes
     */
    private double getEdgeWeight(String source, String target, List<SimilarityEdgeDto> similarities) {
        return similarities.stream()
                .filter(edge -> (edge.getSource().equals(source) && edge.getTarget().equals(target)) ||
                        (edge.getSource().equals(target) && edge.getTarget().equals(source)))
                .findFirst()
                .map(edge -> edge.getWeight().doubleValue())
                .orElse(0.0);
    }
}
