package com.zeref.mapofreddit.similarity.service;

import com.zeref.mapofreddit.similarity.dto.SimilarityEdgeDto;
import com.zeref.mapofreddit.similarity.dto.SimilarityMatrixDto;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SimilarityService {

    /**
     * Calculate Jaccard similarity between two subreddits
     * Jaccard = |A ∩ B| / |A ∪ B|
     */
    public float calculateJaccardSimilarity(Set<String> users1, Set<String> users2) {
        if (users1.isEmpty() && users2.isEmpty()) {
            return 0.0f;
        }

        Set<String> intersection = new HashSet<>(users1);
        intersection.retainAll(users2);

        Set<String> union = new HashSet<>(users1);
        union.addAll(users2);

        return (float) intersection.size() / union.size();
    }

    /**
     * Calculate Cosine similarity between two subreddits
     * Cosine = |A ∩ B| / sqrt(|A| * |B|)
     */
    public float calculateCosineSimilarity(Set<String> users1, Set<String> users2) {
        if (users1.isEmpty() || users2.isEmpty()) {
            return 0.0f;
        }

        Set<String> intersection = new HashSet<>(users1);
        intersection.retainAll(users2);

        double magnitude1 = Math.sqrt(users1.size());
        double magnitude2 = Math.sqrt(users2.size());

        return (float) (intersection.size() / (magnitude1 * magnitude2));
    }

    /**
     * Calculate similarities between all pairs of subreddits
     */
    public List<SimilarityEdgeDto> calculateSimilarities(List<SubredditEntity> subreddits) {
        log.info("Calculating similarities for {} subreddits", subreddits.size());

        List<SimilarityEdgeDto> similarities = new ArrayList<>();

        for (int i = 0; i < subreddits.size(); i++) {
            for (int j = i + 1; j < subreddits.size(); j++) {
                SubredditEntity sub1 = subreddits.get(i);
                SubredditEntity sub2 = subreddits.get(j);

                // Get user sets for both subreddits
                Set<String> users1 = getUserSet(sub1);
                Set<String> users2 = getUserSet(sub2);

                // Calculate similarities
                float jaccardSimilarity = calculateJaccardSimilarity(users1, users2);
                float cosineSimilarity = calculateCosineSimilarity(users1, users2);

                // Only include if similarity is above threshold
                if (jaccardSimilarity > 0.01f || cosineSimilarity > 0.01f) {
                    SimilarityEdgeDto edge = SimilarityEdgeDto.builder()
                            .source(sub1.getName())
                            .target(sub2.getName())
                            .jaccardSimilarity(jaccardSimilarity)
                            .cosineSimilarity(cosineSimilarity)
                            .sharedUsers(intersectionSize(users1, users2))
                            .totalUsers(unionSize(users1, users2))
                            .weight(Math.max(jaccardSimilarity, cosineSimilarity))
                            .build();

                    similarities.add(edge);
                }
            }
        }

        log.info("Calculated {} similarity edges", similarities.size());
        return similarities;
    }

    /**
     * Get similarity matrix for a list of subreddits
     */
    public SimilarityMatrixDto getSimilarityMatrix(List<SubredditEntity> subreddits) {
        List<SimilarityEdgeDto> edges = calculateSimilarities(subreddits);

        Map<String, Map<String, Float>> matrix = new HashMap<>();

        // Initialize matrix with zeros
        for (SubredditEntity sub : subreddits) {
            matrix.put(sub.getName(), new HashMap<>());
            for (SubredditEntity other : subreddits) {
                matrix.get(sub.getName()).put(other.getName(), 0.0f);
            }
        }

        // Fill matrix with similarities
        for (SimilarityEdgeDto edge : edges) {
            matrix.get(edge.getSource()).put(edge.getTarget(), edge.getJaccardSimilarity());
            matrix.get(edge.getTarget()).put(edge.getSource(), edge.getJaccardSimilarity());
        }

        // Set diagonal to 1.0 (self-similarity)
        for (SubredditEntity sub : subreddits) {
            matrix.get(sub.getName()).put(sub.getName(), 1.0f);
        }

        return SimilarityMatrixDto.builder()
                .subreddits(subreddits.stream().map(SubredditEntity::getName).collect(Collectors.toList()))
                .matrix(matrix)
                .build();
    }

    /**
     * Get top similar subreddits for a given subreddit
     */
    public List<SimilarityEdgeDto> getTopSimilarSubreddits(String subredditName,
            List<SubredditEntity> allSubreddits,
            int limit,
            float minSimilarity) {
        SubredditEntity targetSub = allSubreddits.stream()
                .filter(sub -> sub.getName().equals(subredditName))
                .findFirst()
                .orElse(null);

        if (targetSub == null) {
            return new ArrayList<>();
        }

        Set<String> targetUsers = getUserSet(targetSub);

        List<SimilarityEdgeDto> similarities = new ArrayList<>();

        for (SubredditEntity other : allSubreddits) {
            if (!other.getName().equals(subredditName)) {
                Set<String> otherUsers = getUserSet(other);

                float jaccardSimilarity = calculateJaccardSimilarity(targetUsers, otherUsers);

                if (jaccardSimilarity >= minSimilarity) {
                    SimilarityEdgeDto edge = SimilarityEdgeDto.builder()
                            .source(subredditName)
                            .target(other.getName())
                            .jaccardSimilarity(jaccardSimilarity)
                            .cosineSimilarity(calculateCosineSimilarity(targetUsers, otherUsers))
                            .sharedUsers(intersectionSize(targetUsers, otherUsers))
                            .totalUsers(unionSize(targetUsers, otherUsers))
                            .weight(jaccardSimilarity)
                            .build();

                    similarities.add(edge);
                }
            }
        }

        // Sort by similarity and limit results
        return similarities.stream()
                .sorted(Comparator.comparing(SimilarityEdgeDto::getJaccardSimilarity).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * Get user set for a subreddit (placeholder implementation)
     * In a real implementation, this would query the database for actual user data
     */
    private Set<String> getUserSet(SubredditEntity subreddit) {
        // TODO: Implement actual user data retrieval
        // For now, create a synthetic user set based on subreddit characteristics

        Set<String> users = new HashSet<>();
        int userCount = Math.min(subreddit.getSubscribers(), subreddit.getActiveUsers() * 10);

        // Create synthetic users based on subreddit name and subscriber count
        Random random = new Random(subreddit.getName().hashCode()); // Deterministic for same subreddit

        for (int i = 0; i < userCount; i++) {
            if (random.nextFloat() < 0.1f) { // 10% of subscribers are active users
                users.add("user_" + subreddit.getName() + "_" + i);
            }
        }

        return users;
    }

    /**
     * Calculate intersection size between two sets
     */
    private int intersectionSize(Set<String> set1, Set<String> set2) {
        Set<String> intersection = new HashSet<>(set1);
        intersection.retainAll(set2);
        return intersection.size();
    }

    /**
     * Calculate union size between two sets
     */
    private int unionSize(Set<String> set1, Set<String> set2) {
        Set<String> union = new HashSet<>(set1);
        union.addAll(set2);
        return union.size();
    }
}
