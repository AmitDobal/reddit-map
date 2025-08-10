package com.zeref.mapofreddit.subreddit.service;

import com.zeref.mapofreddit.common.exception.ResourceNotFoundException;
import com.zeref.mapofreddit.subreddit.dto.ClusterDto;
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

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class SubredditService {

    private final SubredditRepository subredditRepository;
    private final SubredditMapper subredditMapper;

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

    public List<RelatedSubredditDto> getRelatedSubreddits(String name, Integer limit, Float minSimilarity) {
        // TODO: Implement similarity calculation logic
        // For now, returning empty list
        return List.of();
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
        List<SubredditEntity> subreddits = subredditRepository.searchByNameOrDescription(query);
        return subreddits.stream()
                .map(subredditMapper::toDto)
                .collect(Collectors.toList());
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
}
