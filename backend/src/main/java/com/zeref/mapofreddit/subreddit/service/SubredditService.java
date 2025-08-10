package com.zeref.mapofreddit.subreddit.service;

import com.zeref.mapofreddit.common.exception.ResourceNotFoundException;
import com.zeref.mapofreddit.subreddit.dto.ClusterDto;
import com.zeref.mapofreddit.subreddit.dto.PositionDto;
import com.zeref.mapofreddit.subreddit.dto.RelatedSubredditDto;
import com.zeref.mapofreddit.subreddit.dto.SubredditDetailsDto;
import com.zeref.mapofreddit.subreddit.dto.SubredditDto;
import com.zeref.mapofreddit.subreddit.dto.SubredditSimilarityDto;
import com.zeref.mapofreddit.subreddit.dto.SubredditStatsDto;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import com.zeref.mapofreddit.subreddit.mapper.SubredditMapper;
import com.zeref.mapofreddit.subreddit.repository.SubredditRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import com.zeref.mapofreddit.collection.dto.CollectionRequestDto;
import com.zeref.mapofreddit.collection.dto.CollectionResponseDto;
import com.zeref.mapofreddit.collection.service.CollectionService;
import com.zeref.mapofreddit.similarity.dto.SimilarityEdgeDto;
import com.zeref.mapofreddit.similarity.service.SimilarityService;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class SubredditService {

    private final SubredditRepository subredditRepository;
    private final SubredditMapper subredditMapper;
    private final CollectionService collectionService;
    private final SimilarityService similarityService;

    public SubredditDto getSubredditByName(String name) {
        SubredditEntity subreddit = subredditRepository.findByName(name)
                .orElseThrow(() -> new ResourceNotFoundException("Subreddit", "name", name));
        return subredditMapper.toDto(subreddit);
    }

    public SubredditDetailsDto getSubredditDetails(String name) {
        SubredditEntity subreddit = subredditRepository.findByName(name)
                .orElseThrow(() -> new ResourceNotFoundException("Subreddit", "name", name));

        SubredditDetailsDto detailsDto = new SubredditDetailsDto();
        detailsDto.setSubreddit(subredditMapper.toDto(subreddit));

        // TODO: Add stats and cluster data from respective services
        // For now, creating placeholder data
        SubredditStatsDto stats = new SubredditStatsDto();
        stats.setTotalPosts(0);
        stats.setTotalComments(0);
        stats.setUniqueUsers(0);
        stats.setAvgScore(0.0f);
        stats.setGrowthRate(0.0f);
        detailsDto.setStats(stats);

        ClusterDto cluster = new ClusterDto();
        cluster.setId(1);
        cluster.setName("Default Cluster");
        cluster.setConfidence(0.95f);
        detailsDto.setCluster(cluster);

        return detailsDto;
    }

    /**
     * Get subreddit details with hybrid data collection strategy
     * First checks database, then triggers real-time collection if needed
     */
    public SubredditDetailsDto getSubredditDetailsWithCollection(String name) {
        log.info("Getting subreddit details with collection strategy: {}", name);

        // First, try to get from database
        Optional<SubredditEntity> subredditOpt = subredditRepository.findByName(name);

        SubredditEntity subreddit;
        if (subredditOpt.isEmpty()) {
            log.info("Subreddit not found in database, triggering real-time collection: {}", name);

            // Trigger real-time collection
            try {
                CollectionRequestDto request = new CollectionRequestDto();
                request.setLimit(100);
                request.setDataType("comments");

                CollectionResponseDto response = collectionService.collectOnDemand(name, request);

                if ("completed".equals(response.getStatus())) {
                    // TODO: Process collected data and save to database
                    log.info("Real-time collection completed for: {}", name);

                    // For now, create a placeholder subreddit
                    subreddit = createPlaceholderSubreddit(name);
                } else {
                    log.warn("Real-time collection failed for: {}", name);
                    throw new ResourceNotFoundException("Subreddit", "name", name);
                }
            } catch (Exception e) {
                log.error("Error during real-time collection for: {}", name, e);
                throw new ResourceNotFoundException("Subreddit", "name", name);
            }
        } else {
            subreddit = subredditOpt.get();
        }

        return mapToSubredditDetailsDto(subreddit);
    }

    /**
     * Search subreddits with hybrid strategy
     * Returns cached results for popular subreddits, triggers collection for new
     * ones
     */
    public List<SubredditDto> searchSubredditsWithCollection(String query) {
        log.info("Searching subreddits with collection strategy: {}", query);

        // First, search in database
        List<SubredditEntity> existingResults = subredditRepository.searchByNameOrDescription(query);

        if (existingResults.isEmpty()) {
            log.info("No results found in database, triggering collection for: {}", query);

            // Try to collect data for the search term
            try {
                CollectionRequestDto request = new CollectionRequestDto();
                request.setLimit(50);
                request.setDataType("subreddits");

                CollectionResponseDto response = collectionService.collectOnDemand(query, request);

                if ("completed".equals(response.getStatus())) {
                    // TODO: Process collected data and save to database
                    log.info("Collection completed for search term: {}", query);

                    // For now, return empty list
                    return new ArrayList<>();
                }
            } catch (Exception e) {
                log.error("Error during search collection for: {}", query, e);
            }
        }

        return existingResults.stream()
                .map(subredditMapper::toDto)
                .collect(Collectors.toList());
    }

    public List<RelatedSubredditDto> getRelatedSubreddits(String name, Integer limit, Float minSimilarity) {
        log.info("Getting related subreddits for: {} with limit: {} and min similarity: {}",
                name, limit, minSimilarity);

        // Get all subreddits
        List<SubredditEntity> allSubreddits = subredditRepository.findByIsActiveTrue();

        // Get similar subreddits using similarity service
        List<SimilarityEdgeDto> similarities = similarityService.getTopSimilarSubreddits(
                name, allSubreddits, limit, minSimilarity);

        // Convert to RelatedSubredditDto
        return similarities.stream()
                .map(edge -> {
                    SubredditEntity targetSub = allSubreddits.stream()
                            .filter(sub -> sub.getName().equals(edge.getTarget()))
                            .findFirst()
                            .orElse(null);

                    if (targetSub != null) {
                        return RelatedSubredditDto.builder()
                                .name(edge.getTarget())
                                .similarity(edge.getJaccardSimilarity())
                                .sharedUsers(edge.getSharedUsers())
                                .position(PositionDto.builder()
                                        .x(0.0f) // Will be calculated by position service
                                        .y(0.0f)
                                        .build())
                                .build();
                    }
                    return null;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    public SubredditSimilarityDto getSubredditSimilarity(String source, String target) {
        // TODO: Implement similarity calculation logic
        // For now, returning placeholder data
        SubredditSimilarityDto similarityDto = new SubredditSimilarityDto();
        similarityDto.setSource(source);
        similarityDto.setTarget(target);
        similarityDto.setJaccardSimilarity(0.85f);
        similarityDto.setCosineSimilarity(0.82f);
        similarityDto.setSharedUsers(15000);
        similarityDto.setTotalUsers(17650);
        similarityDto.setRelationshipStrength("strong");
        return similarityDto;
    }

    public Page<SubredditDto> getAllSubreddits(Pageable pageable) {
        Page<SubredditEntity> subreddits = subredditRepository.findByIsActiveTrue(pageable);
        return subreddits.map(subredditMapper::toDto);
    }

    public List<SubredditDto> searchSubreddits(String query) {
        log.info("Searching subreddits with query: {}", query);

        // 1. Search database first
        List<SubredditEntity> existingResults = subredditRepository.searchByNameOrDescription(query);
        log.info("Found {} existing results in database for query: {}", existingResults.size(), query);

        // 2. If no results, trigger real-time collection
        if (existingResults.isEmpty()) {
            log.info("No results found in database, triggering real-time collection for: {}", query);

            try {
                CollectionRequestDto request = new CollectionRequestDto();
                request.setLimit(50);
                request.setDataType("subreddits");

                CollectionResponseDto response = collectionService.collectOnDemand(query, request);

                if ("completed".equals(response.getStatus())) {
                    log.info("Real-time collection completed for: {}", query);

                    // Re-search database after collection
                    existingResults = subredditRepository.searchByNameOrDescription(query);
                    log.info("Found {} results after collection for query: {}", existingResults.size(), query);
                } else {
                    log.warn("Real-time collection failed for: {}", query);
                }
            } catch (Exception e) {
                log.error("Error during search collection for: {}", query, e);
            }
        }

        List<SubredditDto> results = existingResults.stream()
                .map(subredditMapper::toDto)
                .collect(Collectors.toList());

        log.info("Returning {} search results for query: {}", results.size(), query);
        return results;
    }

    public List<String> getAutocompleteSuggestions(String query) {
        List<SubredditEntity> subreddits = subredditRepository.findByNameStartingWithOrderBySubscribersDesc(
                query, Pageable.ofSize(10));
        return subreddits.stream()
                .map(SubredditEntity::getName)
                .collect(Collectors.toList());
    }

    public SubredditDto createSubreddit(SubredditDto subredditDto) {
        SubredditEntity subreddit = subredditMapper.toEntity(subredditDto);
        subreddit = subredditRepository.save(subreddit);
        return subredditMapper.toDto(subreddit);
    }

    public SubredditDto updateSubreddit(String name, SubredditDto subredditDto) {
        SubredditEntity existingSubreddit = subredditRepository.findByName(name)
                .orElseThrow(() -> new ResourceNotFoundException("Subreddit", "name", name));

        // Update fields
        existingSubreddit.setDisplayName(subredditDto.getDisplayName());
        existingSubreddit.setDescription(subredditDto.getDescription());
        existingSubreddit.setSubscribers(subredditDto.getSubscribers());
        existingSubreddit.setActiveUsers(subredditDto.getActiveUsers());
        existingSubreddit.setIsActive(subredditDto.getIsActive());

        existingSubreddit = subredditRepository.save(existingSubreddit);
        return subredditMapper.toDto(existingSubreddit);
    }

    public void deleteSubreddit(String name) {
        SubredditEntity subreddit = subredditRepository.findByName(name)
                .orElseThrow(() -> new ResourceNotFoundException("Subreddit", "name", name));
        subreddit.setIsActive(false);
        subredditRepository.save(subreddit);
    }

    /**
     * Create a placeholder subreddit entity for real-time collected data
     */
    private SubredditEntity createPlaceholderSubreddit(String name) {
        SubredditEntity subreddit = new SubredditEntity();
        subreddit.setName(name);
        subreddit.setDisplayName(name);
        subreddit.setDescription("Data collected in real-time");
        subreddit.setSubscribers(0);
        subreddit.setActiveUsers(0);
        subreddit.setCreatedUtc(LocalDateTime.now());
        subreddit.setLastUpdated(LocalDateTime.now());
        subreddit.setIsActive(true);

        // TODO: Save to database
        return subreddit;
    }

    /**
     * Map subreddit entity to details DTO
     */
    private SubredditDetailsDto mapToSubredditDetailsDto(SubredditEntity subreddit) {
        SubredditDetailsDto detailsDto = new SubredditDetailsDto();
        detailsDto.setSubreddit(subredditMapper.toDto(subreddit));

        // TODO: Add stats and cluster data from respective services
        // For now, creating placeholder data
        SubredditStatsDto stats = new SubredditStatsDto();
        stats.setTotalPosts(0);
        stats.setTotalComments(0);
        stats.setUniqueUsers(0);
        stats.setAvgScore(0.0f);
        stats.setGrowthRate(0.0f);
        detailsDto.setStats(stats);

        ClusterDto cluster = new ClusterDto();
        cluster.setId(1);
        cluster.setName("Default Cluster");
        cluster.setConfidence(0.95f);
        detailsDto.setCluster(cluster);

        return detailsDto;
    }

}
