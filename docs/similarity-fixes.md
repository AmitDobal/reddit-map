# Similarity Calculation Fixes

## Issue: Missing Edges in Network Visualization

The network visualization was not showing edges (connections) between subreddits even after comprehensive data collection. This was due to several issues in the similarity calculation and retrieval process.

## Root Causes Identified

### 1. **Missing Similarity Calculation After Collection**

- **Problem**: After collecting comprehensive data for a new subreddit, similarities were not being calculated and saved
- **Impact**: New subreddits appeared as isolated nodes without connections
- **Location**: `MapDataService.generateSubredditMapData()`

### 2. **Database vs On-the-Fly Calculation Mismatch**

- **Problem**: `getTopSimilarSubreddits()` method was calculating similarities on-the-fly instead of using pre-calculated database values
- **Impact**: Even when similarities were saved to database, they weren't being retrieved
- **Location**: `SimilarityService.getTopSimilarSubreddits()`

### 3. **High Similarity Threshold**

- **Problem**: Default similarity threshold was 0.01, which was too high for many subreddit relationships
- **Impact**: Valid similarities below 0.01 were being filtered out
- **Location**: Multiple places in similarity calculation

## Fixes Implemented

### 1. **Added Similarity Calculation After Collection**

**File**: `MapDataService.generateSubredditMapData()`

**Before**:

```java
// Only collected data, no similarity calculation
comprehensiveCollectionService.collectSubredditData(subredditName);
```

**After**:

```java
// Collect data AND calculate similarities
comprehensiveCollectionService.collectSubredditData(subredditName);

// Calculate and save similarities for the new subreddit
List<SubredditEntity> subredditsForSimilarity = allSubreddits.stream()
    .filter(sub -> sub.getName().equals(subredditName) ||
            subredditRepository.countUserSubredditActivityBySubreddit(sub) > 0)
    .collect(Collectors.toList());

if (subredditsForSimilarity.size() > 1) {
    List<SimilarityEdgeDto> newSimilarities = similarityService.calculateSimilarities(subredditsForSimilarity);
    similarityService.saveSimilaritiesToDatabase(newSimilarities);
}
```

### 2. **Enhanced Similarity Retrieval**

**File**: `SimilarityService.getTopSimilarSubreddits()`

**Before**:

```java
// Always calculated on-the-fly, ignored database
Set<String> targetUsers = getUserSet(targetSub);
// ... calculate similarities for each subreddit
```

**After**:

```java
// First try database, fall back to calculation
List<SimilarityEdgeDto> databaseSimilarities = getSimilaritiesFromDatabaseForSubreddit(subredditName, minSimilarity);

if (!databaseSimilarities.isEmpty()) {
    return databaseSimilarities.stream()
        .limit(limit)
        .collect(Collectors.toList());
}

// Fall back to on-the-fly calculation if no database data
```

**New Method Added**:

```java
public List<SimilarityEdgeDto> getSimilaritiesFromDatabaseForSubreddit(String subredditName, float minSimilarity) {
    List<SubredditSimilarityEntity> entities = similarityRepository.findSimilaritiesBySubredditName(subredditName, minSimilarity);

    return entities.stream()
        .map(this::convertToDto)
        .sorted(Comparator.comparing(SimilarityEdgeDto::getJaccardSimilarity).reversed())
        .collect(Collectors.toList());
}
```

### 3. **Lowered Similarity Thresholds**

**File**: `MapController.getSubredditMapData()`

**Before**:

```java
@RequestParam(defaultValue = "0.01") Float minSimilarity
```

**After**:

```java
@RequestParam(defaultValue = "0.001") Float minSimilarity
```

**File**: `SimilarityService.calculateSimilarities()`

**Before**:

```java
if (jaccardSimilarity > 0.01f || cosineSimilarity > 0.01f) {
```

**After**:

```java
if (jaccardSimilarity > 0.001f || cosineSimilarity > 0.001f) {
```

## Technical Details

### **Similarity Calculation Process**

1. **Data Collection**: Comprehensive user data is collected for new subreddits
2. **User Activity Check**: Verify that user-subreddit relationships exist
3. **Similarity Calculation**: Calculate Jaccard and Cosine similarities between subreddits
4. **Database Storage**: Save similarities to `SubredditSimilarityEntity` table
5. **Retrieval**: Use database similarities first, fall back to calculation

### **Similarity Metrics**

- **Jaccard Similarity**: `|A ∩ B| / |A ∪ B|` (intersection over union)
- **Cosine Similarity**: `|A ∩ B| / sqrt(|A| * |B|)` (normalized intersection)
- **Threshold**: 0.001 (0.1%) - much more inclusive than previous 0.01 (1%)

### **Database Schema**

```sql
-- SubredditSimilarityEntity table
CREATE TABLE subreddit_similarity (
    id BIGINT PRIMARY KEY,
    subreddit_a_id BIGINT,
    subreddit_b_id BIGINT,
    jaccard_similarity FLOAT,
    cosine_similarity FLOAT,
    shared_users INTEGER,
    total_users INTEGER
);
```

## Expected Results

### **Before Fixes**

- ❌ New subreddits appeared as isolated nodes
- ❌ No edges visible in network visualization
- ❌ Similarities calculated but not used
- ❌ High threshold filtered out valid connections

### **After Fixes**

- ✅ New subreddits get similarity calculations after collection
- ✅ Edges appear in network visualization
- ✅ Database similarities are used first
- ✅ Lower threshold captures more relationships
- ✅ Fallback to on-the-fly calculation if needed

## Testing

### **Test Scenario**

1. Search for a new subreddit (e.g., "programming")
2. Click on the subreddit to view map data
3. Verify that edges/connections appear

### **Expected Logs**

```
INFO: Subreddit programming has no user data, triggering comprehensive collection
INFO: After collection, subreddit programming has 150 user activities
INFO: Calculating similarities for 25 subreddits including new subreddit: programming
INFO: Saved 24 similarity relationships for subreddit: programming
INFO: Getting top similar subreddits for: programming with limit: 20 and min similarity: 0.001
INFO: Found 24 similarities in database for subreddit: programming
```

### **Verification**

- Check database: `SELECT COUNT(*) FROM subreddit_similarity WHERE subreddit_a_id = (SELECT id FROM subreddit WHERE name = 'programming') OR subreddit_b_id = (SELECT id FROM subreddit WHERE name = 'programming')`
- Check API response: Map data should include edges array with similarity relationships
- Check frontend: Network visualization should show connected nodes

## Performance Impact

### **Positive Changes**

- **Faster retrieval**: Database lookups are faster than on-the-fly calculations
- **Better caching**: Similarities are persisted and reused
- **More connections**: Lower threshold shows more relationships

### **Considerations**

- **Storage**: More similarity records in database
- **Calculation time**: Initial similarity calculation takes 1-3 seconds
- **Memory**: Similarity data cached for better performance

## Future Improvements

### **Potential Enhancements**

1. **Async calculation**: Background similarity calculation to avoid blocking
2. **Incremental updates**: Only recalculate when new data is added
3. **Smart thresholds**: Dynamic thresholds based on subreddit size
4. **Batch processing**: Calculate similarities for multiple subreddits at once
5. **Similarity metrics**: Add more similarity algorithms (Pearson, Spearman, etc.)

### **Monitoring**

- **Similarity calculation success rates**
- **Database storage efficiency**
- **Retrieval performance**
- **Edge density in network visualization**
