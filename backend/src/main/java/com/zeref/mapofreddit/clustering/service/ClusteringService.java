package com.zeref.mapofreddit.clustering.service;

import com.zeref.mapofreddit.clustering.dto.ClusterDto;
import com.zeref.mapofreddit.similarity.dto.SimilarityEdgeDto;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClusteringService {

    /**
     * Cluster subreddits using a simple community detection algorithm
     * Based on similarity edges and modularity optimization
     */
    public List<ClusterDto> clusterSubreddits(List<SubredditEntity> subreddits,
            List<SimilarityEdgeDto> similarities) {
        log.info("Clustering {} subreddits", subreddits.size());

        if (subreddits.isEmpty()) {
            return new ArrayList<>();
        }

        // Create adjacency map
        Map<String, Set<String>> adjacencyMap = createAdjacencyMap(similarities);

        // Perform clustering using Louvain-like algorithm
        Map<String, Integer> clusterAssignments = louvainClustering(adjacencyMap, similarities);

        // Group subreddits by cluster
        Map<Integer, List<SubredditEntity>> clusters = groupByCluster(subreddits, clusterAssignments);

        // Convert to DTOs
        List<ClusterDto> clusterDtos = new ArrayList<>();
        int clusterId = 0;

        for (Map.Entry<Integer, List<SubredditEntity>> entry : clusters.entrySet()) {
            List<SubredditEntity> clusterSubreddits = entry.getValue();

            ClusterDto clusterDto = ClusterDto.builder()
                    .id(clusterId++)
                    .name(generateClusterName(clusterSubreddits))
                    .subreddits(clusterSubreddits.stream()
                            .map(SubredditEntity::getName)
                            .collect(Collectors.toList()))
                    .size(clusterSubreddits.size())
                    .totalSubscribers(clusterSubreddits.stream()
                            .mapToInt(SubredditEntity::getSubscribers)
                            .sum())
                    .color(generateClusterColor(clusterId))
                    .confidence(calculateClusterConfidence(clusterSubreddits, similarities))
                    .build();

            clusterDtos.add(clusterDto);
        }

        log.info("Created {} clusters", clusterDtos.size());
        return clusterDtos;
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
     * Simplified Louvain clustering algorithm
     */
    private Map<String, Integer> louvainClustering(Map<String, Set<String>> adjacencyMap,
            List<SimilarityEdgeDto> similarities) {
        // Initialize each node in its own cluster
        Map<String, Integer> clusterAssignments = new HashMap<>();
        int clusterId = 0;

        for (String node : adjacencyMap.keySet()) {
            clusterAssignments.put(node, clusterId++);
        }

        boolean improved = true;
        int iterations = 0;
        int maxIterations = 10;

        while (improved && iterations < maxIterations) {
            improved = false;
            iterations++;

            // Try to move each node to a better cluster
            for (String node : adjacencyMap.keySet()) {
                int bestCluster = findBestCluster(node, adjacencyMap, clusterAssignments, similarities);
                int currentCluster = clusterAssignments.get(node);

                if (bestCluster != currentCluster) {
                    clusterAssignments.put(node, bestCluster);
                    improved = true;
                }
            }
        }

        log.info("Louvain clustering completed in {} iterations", iterations);
        return clusterAssignments;
    }

    /**
     * Find the best cluster for a node based on modularity gain
     */
    private int findBestCluster(String node,
            Map<String, Set<String>> adjacencyMap,
            Map<String, Integer> clusterAssignments,
            List<SimilarityEdgeDto> similarities) {

        Set<String> neighbors = adjacencyMap.getOrDefault(node, new HashSet<>());
        Map<Integer, Double> clusterScores = new HashMap<>();

        // Calculate score for each possible cluster
        for (String neighbor : neighbors) {
            int neighborCluster = clusterAssignments.get(neighbor);
            double edgeWeight = getEdgeWeight(node, neighbor, similarities);

            clusterScores.merge(neighborCluster, edgeWeight, Double::sum);
        }

        // Find cluster with highest score
        return clusterScores.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(clusterAssignments.get(node));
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

    /**
     * Group subreddits by their cluster assignments
     */
    private Map<Integer, List<SubredditEntity>> groupByCluster(List<SubredditEntity> subreddits,
            Map<String, Integer> clusterAssignments) {
        Map<Integer, List<SubredditEntity>> clusters = new HashMap<>();

        for (SubredditEntity subreddit : subreddits) {
            Integer clusterId = clusterAssignments.get(subreddit.getName());
            if (clusterId != null) {
                clusters.computeIfAbsent(clusterId, k -> new ArrayList<>()).add(subreddit);
            }
        }

        return clusters;
    }

    /**
     * Generate a meaningful name for a cluster based on its subreddits
     */
    private String generateClusterName(List<SubredditEntity> clusterSubreddits) {
        if (clusterSubreddits.isEmpty()) {
            return "Unknown Cluster";
        }

        // Simple heuristic: use the subreddit with the most subscribers
        SubredditEntity largest = clusterSubreddits.stream()
                .max(Comparator.comparing(SubredditEntity::getSubscribers))
                .orElse(clusterSubreddits.get(0));

        String baseName = largest.getDisplayName();

        // Add category based on subreddit characteristics
        if (baseName.toLowerCase().contains("programming") ||
                baseName.toLowerCase().contains("javascript") ||
                baseName.toLowerCase().contains("python")) {
            return "Programming & Development";
        } else if (baseName.toLowerCase().contains("gaming") ||
                baseName.toLowerCase().contains("game")) {
            return "Gaming & Entertainment";
        } else if (baseName.toLowerCase().contains("startup") ||
                baseName.toLowerCase().contains("entrepreneur") ||
                baseName.toLowerCase().contains("saas")) {
            return "Business & Technology";
        } else if (baseName.toLowerCase().contains("movie") ||
                baseName.toLowerCase().contains("film")) {
            return "Entertainment & Media";
        } else {
            return baseName + " & Related";
        }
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
     * Calculate confidence score for a cluster
     */
    private float calculateClusterConfidence(List<SubredditEntity> clusterSubreddits,
            List<SimilarityEdgeDto> similarities) {
        if (clusterSubreddits.size() < 2) {
            return 1.0f;
        }

        // Calculate average similarity within the cluster
        float totalSimilarity = 0.0f;
        int similarityCount = 0;

        for (int i = 0; i < clusterSubreddits.size(); i++) {
            for (int j = i + 1; j < clusterSubreddits.size(); j++) {
                String sub1 = clusterSubreddits.get(i).getName();
                String sub2 = clusterSubreddits.get(j).getName();

                float similarity = (float) getEdgeWeight(sub1, sub2, similarities);
                totalSimilarity += similarity;
                similarityCount++;
            }
        }

        return similarityCount > 0 ? (float) (totalSimilarity / similarityCount) : 0.0f;
    }
}
