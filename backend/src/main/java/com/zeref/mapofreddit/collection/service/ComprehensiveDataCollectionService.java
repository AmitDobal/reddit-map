package com.zeref.mapofreddit.collection.service;

import com.zeref.mapofreddit.collection.dto.CollectionRequestDto;
import com.zeref.mapofreddit.collection.dto.CollectionResponseDto;
import com.zeref.mapofreddit.collection.strategy.DataCollectionStrategy;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import com.zeref.mapofreddit.subreddit.repository.SubredditRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ComprehensiveDataCollectionService {

    private final List<DataCollectionStrategy> collectionStrategies;
    private final SubredditRepository subredditRepository;
    private final DataProcessingService dataProcessingService;

    private final Map<String, LocalDateTime> lastCollectionTimes = new ConcurrentHashMap<>();

    /**
     * Comprehensive data collection for multiple subreddits
     */
    public Map<String, Object> collectComprehensiveData(List<String> subreddits) {
        log.info("Starting comprehensive data collection for {} subreddits", subreddits.size());

        Map<String, Object> results = new HashMap<>();
        results.put("startTime", LocalDateTime.now());
        results.put("totalSubreddits", subreddits.size());
        results.put("successfulCollections", 0);
        results.put("failedCollections", 0);
        results.put("totalUsers", 0);
        results.put("totalComments", 0);
        results.put("totalPosts", 0);

        List<String> successfulSubreddits = new ArrayList<>();
        List<String> failedSubreddits = new ArrayList<>();

        for (String subreddit : subreddits) {
            try {
                log.info("Processing subreddit: r/{}", subreddit);

                // Collect data from Reddit API
                CollectionResponseDto response = collectSubredditData(subreddit);

                if ("completed".equals(response.getStatus())) {
                    successfulSubreddits.add(subreddit);
                    results.put("successfulCollections", (Integer) results.get("successfulCollections") + 1);
                    results.put("totalUsers", (Integer) results.get("totalUsers") + response.getUsersFound());
                    results.put("totalComments",
                            (Integer) results.get("totalComments") + response.getRecordsCollected());

                    log.info("Successfully collected data for r/{}: {} users, {} records",
                            subreddit, response.getUsersFound(), response.getRecordsCollected());
                } else {
                    failedSubreddits.add(subreddit);
                    results.put("failedCollections", (Integer) results.get("failedCollections") + 1);
                    log.warn("Failed to collect data for r/{}: {}", subreddit, response.getErrorMessage());
                }

                // Rate limiting - wait between requests
                Thread.sleep(2000);

            } catch (Exception e) {
                failedSubreddits.add(subreddit);
                results.put("failedCollections", (Integer) results.get("failedCollections") + 1);
                log.error("Error collecting data for r/{}: {}", subreddit, e.getMessage());
            }
        }

        results.put("endTime", LocalDateTime.now());
        results.put("successfulSubreddits", successfulSubreddits);
        results.put("failedSubreddits", failedSubreddits);
        results.put("dataStatistics", dataProcessingService.getDataStatistics());

        log.info("Comprehensive data collection completed. Success: {}, Failed: {}",
                results.get("successfulCollections"), results.get("failedCollections"));

        return results;
    }

    /**
     * Collect data for a single subreddit
     */
    public CollectionResponseDto collectSubredditData(String subreddit) {
        log.info("Collecting data for subreddit: r/{}", subreddit);

        try {
            // Check if we have recent data
            if (isSubredditRecentlyCollected(subreddit)) {
                log.info("Recent data available for r/{}, skipping collection", subreddit);
                return getLastCollectionResponse(subreddit);
            }

            // Try Reddit API first
            DataCollectionStrategy redditStrategy = getStrategy("REDDIT_API");
            if (redditStrategy.isAvailable()) {
                CollectionRequestDto request = new CollectionRequestDto();
                request.setLimit(500);
                request.setDataType("comments");
                request.setTimeframe("week");

                CollectionResponseDto response = redditStrategy.collectData(subreddit, request);

                if ("completed".equals(response.getStatus())) {
                    // Process the collected data
                    processCollectedData(subreddit, response);
                    updateCollectionStatus(subreddit, response);
                }

                return response;
            }

            // Fall back to Pushshift API
            DataCollectionStrategy pushshiftStrategy = getStrategy("PUSHSHIFT_API");
            if (pushshiftStrategy.isAvailable()) {
                CollectionRequestDto request = new CollectionRequestDto();
                request.setLimit(1000);
                request.setDataType("comments");
                request.setStartDate(LocalDateTime.now().minusDays(30));
                request.setEndDate(LocalDateTime.now());

                CollectionResponseDto response = pushshiftStrategy.collectData(subreddit, request);

                if ("completed".equals(response.getStatus())) {
                    // Process the collected data
                    processCollectedData(subreddit, response);
                    updateCollectionStatus(subreddit, response);
                }

                return response;
            }

            throw new RuntimeException("No available data collection strategies");

        } catch (Exception e) {
            log.error("Error collecting data for r/{}: {}", subreddit, e.getMessage());
            return new CollectionResponseDto(
                    subreddit,
                    0,
                    0,
                    "0.0",
                    "failed",
                    LocalDateTime.now(),
                    e.getMessage(),
                    null);
        }
    }

    /**
     * Process collected data and store user-subreddit relationships
     */
    private void processCollectedData(String subreddit, CollectionResponseDto response) {
        try {
            // Convert response to data structure for processing
            Map<String, Object> collectedData = convertResponseToProcessingData(subreddit, response);

            // Update subreddit information (including subscriber count)
            if (response.getRawData() != null) {
                dataProcessingService.updateSubredditInfo(subreddit, response.getRawData());
            }

            // Process user-subreddit relationships
            dataProcessingService.processUserSubredditRelationships(subreddit, collectedData);

            log.info("Successfully processed data for r/{}", subreddit);

        } catch (Exception e) {
            log.error("Error processing data for r/{}: {}", subreddit, e.getMessage());
        }
    }

    /**
     * Convert CollectionResponseDto to data structure for processing
     */
    private Map<String, Object> convertResponseToProcessingData(String subreddit, CollectionResponseDto response) {
        Map<String, Object> data = new HashMap<>();

        data.put("subreddit", subreddit);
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
     * Get popular subreddits for comprehensive collection
     */
    public List<String> getPopularSubredditsForCollection() {
         return Arrays.asList(
                // Programming & Technology
                 "javascript", "python");
    }
//        return Arrays.asList(
//                // Programming & Technology
//                "programming", "javascript", "python", "java", "webdev", "reactjs", "vuejs", "angular", "nodejs",
//                "golang", "rust", "cpp", "csharp", "php", "ruby", "swift", "kotlin", "scala", "r", "matlab",
//                "sql", "docker", "kubernetes", "aws", "azure", "gcp", "devops", "git", "linux", "windows",
//
//                // Technology & Science
//                "technology", "science", "space", "physics", "chemistry", "biology", "math", "engineering",
//                "robotics", "ai", "machinelearning", "datascience", "cybersecurity", "privacy",
//                "cryptocurrency", "blockchain", "bitcoin", "ethereum", "teslamotors", "spacex", "nasa",
//
//                // Entertainment
//                "movies", "television", "music", "books", "anime", "manga", "netflix", "disneyplus", "hbo",
//                "marvel", "dc", "starwars", "startrek", "gameofthrones", "breakingbad", "strangerthings",
//                "rickandmorty", "southpark", "simpsons",
//
//                // News & Politics
//                "news", "worldnews", "politics", "europe", "canada", "australia", "ukpolitics", "economics",
//                "business", "finance", "investing", "wallstreetbets", "stocks", "elonmusk", "tesla",
//
//                // Lifestyle
//                "fitness", "running", "weightlifting", "yoga", "cycling", "swimming", "food", "cooking",
//                "recipes", "baking", "grilling", "vegetarian", "vegan", "travel", "backpacking",
//                "digitalnomad", "solotravel", "photography", "art", "design", "architecture", "fashion",
//
//                // Gaming
//                "gaming", "pcgaming", "ps5", "xboxone", "nintendo", "steam", "epicgames", "minecraft",
//                "fortnite", "valorant", "csgo", "dota2", "leagueoflegends", "overwatch", "apexlegends",
//                "pubg", "cod", "fifa", "nba2k", "rocketleague", "stardewvalley", "terraria", "factorio",
//
//                // Education
//                "learnprogramming", "learnpython", "learnjavascript", "learnjava", "history", "philosophy",
//                "psychology", "sociology", "literature", "writing", "languagelearning", "esl", "college",
//                "university", "gradschool", "phd", "academia");
//    }
        /*return Arrays.asList(
                // Programming & Technology
                "programming", "javascript", "python", "java", "webdev", "reactjs", "vuejs", "angular", "nodejs",
                "golang", "rust", "cpp", "csharp", "php", "ruby", "swift", "kotlin", "scala", "r", "matlab",
                "sql", "docker", "kubernetes", "aws", "azure", "gcp", "devops", "git", "linux", "windows",

                // Gaming
                "gaming", "pcgaming", "ps5", "xboxone", "nintendo", "steam", "epicgames", "minecraft",
                "fortnite", "valorant", "csgo", "dota2", "leagueoflegends", "overwatch", "apexlegends",
                "pubg", "cod", "fifa", "nba2k", "rocketleague", "stardewvalley", "terraria", "factorio",

                // Technology & Science
                "technology", "science", "space", "physics", "chemistry", "biology", "math", "engineering",
                "robotics", "ai", "machinelearning", "datascience", "cybersecurity", "privacy",
                "cryptocurrency", "blockchain", "bitcoin", "ethereum", "teslamotors", "spacex", "nasa",

                // Entertainment
                "movies", "television", "music", "books", "anime", "manga", "netflix", "disneyplus", "hbo",
                "marvel", "dc", "starwars", "startrek", "gameofthrones", "breakingbad", "strangerthings",
                "rickandmorty", "southpark", "simpsons",

                // News & Politics
                "news", "worldnews", "politics", "europe", "canada", "australia", "ukpolitics", "economics",
                "business", "finance", "investing", "wallstreetbets", "stocks", "elonmusk", "tesla",

                // Lifestyle
                "fitness", "running", "weightlifting", "yoga", "cycling", "swimming", "food", "cooking",
                "recipes", "baking", "grilling", "vegetarian", "vegan", "travel", "backpacking",
                "digitalnomad", "solotravel", "photography", "art", "design", "architecture", "fashion",

                // Education
                "learnprogramming", "learnpython", "learnjavascript", "learnjava", "history", "philosophy",
                "psychology", "sociology", "literature", "writing", "languagelearning", "esl", "college",
                "university", "gradschool", "phd", "academia");
    }*/

    /**
     * Collect data for popular subreddits in batches
     */
    public Map<String, Object> collectPopularSubredditsInBatches(int batchSize) {
        List<String> popularSubreddits = getPopularSubredditsForCollection();
        log.info("Starting batch collection for {} popular subreddits", popularSubreddits.size());

        Map<String, Object> overallResults = new HashMap<>();
        overallResults.put("totalSubreddits", popularSubreddits.size());
        overallResults.put("batches", new ArrayList<>());
        overallResults.put("startTime", LocalDateTime.now());

        int totalSuccessful = 0;
        int totalFailed = 0;

        // Process in batches
        for (int i = 0; i < popularSubreddits.size(); i += batchSize) {
            int endIndex = Math.min(i + batchSize, popularSubreddits.size());
            List<String> batch = popularSubreddits.subList(i, endIndex);

            log.info("Processing batch {}/{}: {} subreddits",
                    (i / batchSize) + 1, (popularSubreddits.size() + batchSize - 1) / batchSize, batch.size());

            Map<String, Object> batchResults = collectComprehensiveData(batch);

            totalSuccessful += (Integer) batchResults.get("successfulCollections");
            totalFailed += (Integer) batchResults.get("failedCollections");

            ((List<Object>) overallResults.get("batches")).add(batchResults);

            // Wait between batches to avoid rate limiting
            try {
                Thread.sleep(5000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        overallResults.put("endTime", LocalDateTime.now());
        overallResults.put("totalSuccessful", totalSuccessful);
        overallResults.put("totalFailed", totalFailed);
        overallResults.put("finalStatistics", dataProcessingService.getDataStatistics());

        log.info("Batch collection completed. Total Success: {}, Total Failed: {}", totalSuccessful, totalFailed);

        return overallResults;
    }

    /**
     * Check if subreddit was recently collected
     */
    private boolean isSubredditRecentlyCollected(String subreddit) {
        LocalDateTime lastCollection = lastCollectionTimes.get(subreddit);
        if (lastCollection == null) {
            return false;
        }
        return lastCollection.isAfter(LocalDateTime.now().minusHours(6));
    }

    /**
     * Get last collection response for a subreddit
     */
    private CollectionResponseDto getLastCollectionResponse(String subreddit) {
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

        return new CollectionResponseDto(
                subreddit,
                0,
                0,
                "0.0",
                "not_found",
                LocalDateTime.now(),
                "Subreddit not found in database",
                null);
    }

    /**
     * Update collection status
     */
    private void updateCollectionStatus(String subreddit, CollectionResponseDto response) {
        lastCollectionTimes.put(subreddit, response.getCollectedAt());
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
     * Get collection statistics
     */
    public Map<String, Object> getCollectionStatistics() {
        Map<String, Object> stats = new HashMap<>();

        stats.put("lastCollectionTimes", new HashMap<>(lastCollectionTimes));
        stats.put("totalSubredditsCollected", lastCollectionTimes.size());
        stats.put("dataStatistics", dataProcessingService.getDataStatistics());

        return stats;
    }
}
