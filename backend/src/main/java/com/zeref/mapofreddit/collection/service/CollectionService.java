package com.zeref.mapofreddit.collection.service;

import com.zeref.mapofreddit.collection.dto.CollectionRequestDto;
import com.zeref.mapofreddit.collection.dto.CollectionResponseDto;
import com.zeref.mapofreddit.collection.dto.CollectionStatusDto;
import com.zeref.mapofreddit.collection.strategy.DataCollectionStrategy;
import com.zeref.mapofreddit.common.exception.RateLimitExceededException;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import com.zeref.mapofreddit.subreddit.repository.SubredditRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.HashMap;
import java.util.ArrayList;

@Slf4j
@Service
@RequiredArgsConstructor
public class CollectionService {

    private final List<DataCollectionStrategy> collectionStrategies;
    private final SubredditRepository subredditRepository;
    private final DataProcessingService dataProcessingService;

    private final Map<String, LocalDateTime> lastCollectionTimes = new ConcurrentHashMap<>();
    private final Map<String, Integer> collectionCounts = new ConcurrentHashMap<>();

    public CollectionResponseDto collectRedditSubreddits() {
        log.info("Starting Reddit subreddits collection");

        DataCollectionStrategy strategy = getStrategy("REDDIT_API");
        if (!strategy.isAvailable()) {
            throw new RateLimitExceededException("Reddit API", 60, 60);
        }

        CollectionRequestDto request = new CollectionRequestDto();
        request.setLimit(1000);
        request.setDataType("subreddits");

        CollectionResponseDto response = strategy.collectData("all", request);
        updateCollectionStatus("reddit_subreddits", response);

        return response;
    }

    public CollectionResponseDto collectSubredditComments(String subreddit, CollectionRequestDto request) {
        log.info("Collecting comments for subreddit: {}", subreddit);

        DataCollectionStrategy strategy = getStrategy("REDDIT_API");
        if (!strategy.isAvailable()) {
            throw new RateLimitExceededException("Reddit API", 60, 60);
        }

        CollectionResponseDto response = strategy.collectData(subreddit, request);
        updateCollectionStatus("reddit_comments", response);

        // Process and store the collected data to create users and relationships
        processAndStoreCollectedData(subreddit, response);

        return response;
    }

    public CollectionResponseDto collectHistoricalData(String subreddit, CollectionRequestDto request) {
        log.info("Collecting historical data for subreddit: {}", subreddit);

        DataCollectionStrategy strategy = getStrategy("PUSHSHIFT_API");
        if (!strategy.isAvailable()) {
            throw new RateLimitExceededException("Pushshift API", 1000, 60);
        }

        CollectionResponseDto response = strategy.collectData(subreddit, request);
        updateCollectionStatus("pushshift_historical", response);

        // Process and store the collected data to create users and relationships
        processAndStoreCollectedData(subreddit, response);

        return response;
    }

    public CollectionStatusDto getCollectionStatus() {
        log.info("Getting collection status");

        CollectionStatusDto status = new CollectionStatusDto();
        status.setLastRedditCollection(lastCollectionTimes.get("reddit_subreddits"));
        status.setLastPushshiftCollection(lastCollectionTimes.get("pushshift_historical"));
        status.setTotalSubreddits(collectionCounts.getOrDefault("subreddits", 0));
        status.setTotalComments(collectionCounts.getOrDefault("comments", 0));
        status.setCollectionStatus("active");
        status.setProgressPercentage(75.5f);
        status.setEstimatedTimeToCompletion(30);

        return status;
    }

    /**
     * Collect data for popular subreddits in background
     * This runs on a schedule to pre-populate the database
     */
    @Scheduled(fixedRate = 24 * 60 * 60 * 1000) // Daily
    @Transactional
    public void collectPopularSubreddits() {
        log.info("Starting background collection of popular subreddits");

        List<String> popularSubreddits = getPopularSubredditList();

        for (String subreddit : popularSubreddits) {
            try {
                if (!isSubredditRecentlyCollected(subreddit)) {
                    CollectionRequestDto request = new CollectionRequestDto();
                    request.setLimit(500);
                    request.setDataType("comments");

                    DataCollectionStrategy strategy = getStrategy("REDDIT_API");
                    if (strategy.isAvailable()) {
                        CollectionResponseDto response = strategy.collectData(subreddit, request);
                        updateCollectionStatus("background_" + subreddit, response);

                        // Process and store the collected data
                        processAndStoreCollectedData(subreddit, response);

                        log.info("Background collection completed for: {}", subreddit);
                    } else {
                        log.warn("Rate limit reached, skipping background collection for: {}", subreddit);
                        break;
                    }
                }
            } catch (Exception e) {
                log.error("Error in background collection for subreddit: {}", subreddit, e);
            }
        }
    }

    /**
     * Real-time collection for user search requests
     * Called when user searches for a subreddit not in our database
     */
    @Transactional
    public CollectionResponseDto collectOnDemand(String subreddit, CollectionRequestDto request) {
        log.info("Starting on-demand collection for subreddit: {}", subreddit);

        // Check if we have recent data
        if (isSubredditRecentlyCollected(subreddit)) {
            log.info("Recent data available for subreddit: {}", subreddit);
            return getLastCollectionResponse(subreddit);
        }

        // Try Reddit API first (faster, more recent data)
        DataCollectionStrategy strategy = getStrategy("REDDIT_API");
        if (strategy.isAvailable()) {
            CollectionResponseDto response = strategy.collectData(subreddit, request);
            updateCollectionStatus("ondemand_" + subreddit, response);

            // Process and store the collected data
            processAndStoreCollectedData(subreddit, response);

            // Invalidate map cache to ensure new data appears in network
            if ("completed".equals(response.getStatus()) && "comments".equals(request.getDataType())) {
                invalidateMapCache();
                log.info("Invalidated map cache after comprehensive collection for: {}", subreddit);
            }

            return response;
        }

        // Fall back to Pushshift API for historical data
        strategy = getStrategy("PUSHSHIFT_API");
        if (strategy.isAvailable()) {
            CollectionResponseDto response = strategy.collectData(subreddit, request);
            updateCollectionStatus("ondemand_historical_" + subreddit, response);

            // Process and store the collected data
            processAndStoreCollectedData(subreddit, response);

            // Invalidate map cache to ensure new data appears in network
            if ("completed".equals(response.getStatus()) && "comments".equals(request.getDataType())) {
                invalidateMapCache();
                log.info("Invalidated map cache after comprehensive collection for: {}", subreddit);
            }

            return response;
        }

        throw new RateLimitExceededException("All APIs", 60, 60);
    }

    /**
     * Process and store collected data in the database
     */
    private void processAndStoreCollectedData(String subreddit, CollectionResponseDto response) {
        try {
            // Convert CollectionResponseDto to Map for processing
            Map<String, Object> collectedData = convertResponseToMap(response);

            // Update subreddit information (including subscriber count)
            if (response.getRawData() != null) {
                dataProcessingService.updateSubredditInfo(subreddit, response.getRawData());
            }

            // Process user-subreddit relationships
            dataProcessingService.processUserSubredditRelationships(subreddit, collectedData);

            log.info("Successfully processed and stored data for subreddit: {}", subreddit);

        } catch (Exception e) {
            log.error("Error processing collected data for subreddit: {}", subreddit, e);
        }
    }

    /**
     * Convert CollectionResponseDto to Map for data processing
     */
    private Map<String, Object> convertResponseToMap(CollectionResponseDto response) {
        Map<String, Object> data = new HashMap<>();

        // Add basic response data
        data.put("subreddit", response.getSubreddit());
        data.put("recordsCollected", response.getRecordsCollected());
        data.put("usersFound", response.getUsersFound());
        data.put("processingTime", response.getProcessingTime());
        data.put("status", response.getStatus());

        // Use actual raw data from the response if available
        if (response.getRawData() != null) {
            data.putAll(response.getRawData());
        } else {
            // Fallback to empty arrays if no raw data
            data.put("comments", new ArrayList<>());
            data.put("posts", new ArrayList<>());
            data.put("submissions", new ArrayList<>());
        }

        return data;
    }

    /**
     * Ensure subreddit exists in database, create if not
     */
    private SubredditEntity ensureSubredditExists(String subredditName) {
        Optional<SubredditEntity> existing = subredditRepository.findByName(subredditName);

        if (existing.isPresent()) {
            return existing.get();
        }

        // Create new subreddit entity
        SubredditEntity newSubreddit = new SubredditEntity();
        newSubreddit.setName(subredditName);
        newSubreddit.setDisplayName(subredditName);
        newSubreddit.setDescription("Data collected from Reddit API");
        newSubreddit.setSubscribers(0);
        newSubreddit.setActiveUsers(0);
        newSubreddit.setCreatedUtc(LocalDateTime.now());
        newSubreddit.setLastUpdated(LocalDateTime.now());
        newSubreddit.setIsActive(true);

        return subredditRepository.save(newSubreddit);
    }

    /**
     * Update subreddit statistics based on collected data
     */
    private void updateSubredditStatistics(SubredditEntity subreddit, CollectionResponseDto response) {
        subreddit.setLastUpdated(LocalDateTime.now());

        // Update active users count
        if (response.getUsersFound() != null && response.getUsersFound() > 0) {
            subreddit.setActiveUsers(response.getUsersFound());
        }

        subredditRepository.save(subreddit);
    }

    /**
     * Cache subreddit data for fast access (in-memory for now)
     */
    private void cacheSubredditData(String subreddit, CollectionResponseDto response) {
        // TODO: Implement Redis caching when Redis is available
        log.debug("Caching data for subreddit: {}", subreddit);
    }

    /**
     * Check if subreddit data was collected recently (within last 6 hours)
     */
    private boolean isSubredditRecentlyCollected(String subreddit) {
        LocalDateTime lastCollection = lastCollectionTimes.get("reddit_comments_" + subreddit);
        if (lastCollection == null) {
            return false;
        }

        return lastCollection.isAfter(LocalDateTime.now().minusHours(6));
    }

    /**
     * Get the last collection response for a subreddit from database
     */
    private CollectionResponseDto getLastCollectionResponse(String subreddit) {
        // Try to get from database
        Optional<SubredditEntity> subredditEntity = subredditRepository.findByName(subreddit);

        if (subredditEntity.isPresent()) {
            SubredditEntity entity = subredditEntity.get();
            return new CollectionResponseDto(
                    subreddit,
                    100, // Default count
                    entity.getActiveUsers() != null ? entity.getActiveUsers() : 0,
                    "0.1",
                    "completed",
                    entity.getLastUpdated() != null ? entity.getLastUpdated() : LocalDateTime.now(),
                    null,
                    null);
        }

        // Return placeholder response
        return new CollectionResponseDto(
                subreddit,
                100,
                85,
                "0.1",
                "completed",
                LocalDateTime.now(),
                null,
                null);
    }

    /**
     * Get list of popular subreddits to pre-collect from configuration
     */
    private List<String> getPopularSubredditList() {
        // TODO: Move this to configuration file
        return List.of(
                "programming", "javascript", "python", "java", "webdev",
                "gaming", "movies", "music", "books", "science",
                "technology", "news", "worldnews", "politics", "sports",
                "askreddit", "funny", "pics", "videos", "gifs",
                "todayilearned", "explainlikeimfive", "showerthoughts", "writingprompts", "nosleep");
    }

    /**
     * Get collection strategy by name
     */
    private DataCollectionStrategy getStrategy(String strategyName) {
        return collectionStrategies.stream()
                .filter(strategy -> strategy.getStrategyName().equals(strategyName))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Strategy not found: " + strategyName));
    }

    /**
     * Clear collection-related caches (placeholder for future Redis implementation)
     */
    private void clearCollectionCache(String collectionType) {
        // TODO: Implement Redis cache clearing when Redis is available
        log.debug("Cache clearing requested for type: {}", collectionType);
    }

    /**
     * Get rate limit information for all strategies
     */
    public Map<String, DataCollectionStrategy.RateLimitInfo> getRateLimitInfo() {
        return collectionStrategies.stream()
                .collect(Collectors.toMap(
                        DataCollectionStrategy::getStrategyName,
                        DataCollectionStrategy::getRateLimitInfo));
    }

    /**
     * Check if any strategy is available for collection
     */
    public boolean isAnyStrategyAvailable() {
        return collectionStrategies.stream().anyMatch(DataCollectionStrategy::isAvailable);
    }

    /**
     * Get available strategies
     */
    public List<String> getAvailableStrategies() {
        return collectionStrategies.stream()
                .filter(DataCollectionStrategy::isAvailable)
                .map(DataCollectionStrategy::getStrategyName)
                .collect(Collectors.toList());
    }

    /**
     * Invalidate map cache when new data is collected
     */
    @CacheEvict(value = { "full-map-data", "similarities", "clusters", "positions" }, allEntries = true)
    public void invalidateMapCache() {
        log.info("Invalidating map cache due to new data collection");
    }

    /**
     * Update collection status and invalidate cache
     */
    private void updateCollectionStatus(String collectionType, CollectionResponseDto response) {
        lastCollectionTimes.put(collectionType, response.getCollectedAt());

        if ("completed".equals(response.getStatus())) {
            if (collectionType.contains("subreddits")) {
                collectionCounts.merge("subreddits", response.getRecordsCollected(), Integer::sum);
            } else if (collectionType.contains("comments")) {
                collectionCounts.merge("comments", response.getRecordsCollected(), Integer::sum);
            }

            // Invalidate cache when new data is successfully collected
            invalidateMapCache();
        }

        // Clear cache to ensure fresh data
        clearCollectionCache(collectionType);
    }
}
