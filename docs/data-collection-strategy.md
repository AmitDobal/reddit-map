# Data Collection Strategy - Map of Reddit

## 🎯 **Overview**

This document outlines the hybrid data collection strategy for the Map of Reddit project, balancing real-time user experience with efficient resource usage.

## 🏗️ **Strategy: Hybrid Approach**

### **Why Hybrid?**

- **Fast response times** for popular subreddits (pre-collected)
- **Fresh data** for new subreddits (real-time collection)
- **Cost-effective** API usage
- **Scalable** architecture
- **User-driven** data collection

## 📊 **Data Collection Phases**

### **Phase 1: Background Collection (Pre-population)**

**Purpose:** Pre-collect data for popular subreddits to ensure fast response times

**Schedule:** Daily at 2 AM (low traffic time)

**Process:**

```java
@Scheduled(fixedRate = 24 * 60 * 60 * 1000) // Daily
public void collectPopularSubreddits() {
    List<String> popularSubreddits = getPopularSubredditList();

    for (String subreddit : popularSubreddits) {
        if (!isSubredditRecentlyCollected(subreddit)) {
            collectSubredditData(subreddit);
        }
    }
}
```

**Popular Subreddits List:**

- Programming: `programming`, `javascript`, `python`, `java`, `webdev`
- Gaming: `gaming`, `pcgaming`, `ps5`, `xboxone`
- Entertainment: `movies`, `music`, `books`, `television`
- News: `news`, `worldnews`, `politics`, `technology`
- Science: `science`, `space`, `physics`, `chemistry`

### **Phase 2: Real-time Collection (On-Demand)**

**Purpose:** Collect data when users search for subreddits not in our database

**Trigger:** User search for unknown subreddit

**Process:**

```java
public SubredditDetailsDto getSubredditDetailsWithCollection(String name) {
    // 1. Check database first
    SubredditEntity subreddit = subredditRepository.findByName(name);

    if (subreddit == null) {
        // 2. Trigger real-time collection
        CollectionResponseDto response = collectionService.collectOnDemand(name, request);

        if ("completed".equals(response.getStatus())) {
            // 3. Process and store data
            subreddit = processAndStoreData(response);
        }
    }

    return mapToDto(subreddit);
}
```

### **Phase 3: Caching Strategy**

**Purpose:** Optimize response times for frequently accessed data

**Cache Levels:**

1. **L1 Cache (Memory):** Hot subreddits (last 24 hours)
2. **L2 Cache (Redis):** Warm subreddits (last 7 days)
3. **L3 Cache (Database):** All collected data

## 🔄 **Data Flow**

### **User Search Flow**

```
User searches "newsubreddit"
    ↓
Check L1 Cache (Memory)
    ↓ (if not found)
Check L2 Cache (Redis)
    ↓ (if not found)
Check Database
    ↓ (if not found)
Trigger Real-time Collection
    ↓
Reddit API → Process → Store → Return
```

### **Background Collection Flow**

```
Daily Schedule Trigger
    ↓
Get Popular Subreddits List
    ↓
Check Last Collection Time
    ↓ (if > 6 hours)
Collect from Reddit API
    ↓
Process and Store Data
    ↓
Update Cache
```

## 📈 **Rate Limiting Strategy**

### **Reddit API Limits**

- **Requests per minute:** 60
- **Requests per hour:** 1000
- **Strategy:** Token bucket algorithm

### **Pushshift API Limits**

- **Requests per minute:** 1000
- **Strategy:** Fallback for historical data

### **Rate Limiting Implementation**

```java
@Component
public class RateLimiter {
    private final Map<String, TokenBucket> buckets = new ConcurrentHashMap<>();

    public boolean allowRequest(String api) {
        TokenBucket bucket = buckets.computeIfAbsent(api, k -> new TokenBucket());
        return bucket.tryConsume(1);
    }
}
```

## 💾 **Data Storage Strategy**

### **Database Schema**

- **Subreddits:** Core subreddit information
- **Users:** User activity and relationships
- **Comments:** Comment data for similarity calculation
- **Posts:** Post data for statistics
- **Similarities:** Pre-calculated similarity scores
- **Clusters:** Subreddit cluster assignments

### **Caching Strategy**

```java
@Cacheable(value = "subreddit-details", key = "#name")
public SubredditDetailsDto getSubredditDetails(String name) {
    // Implementation
}

@Cacheable(value = "related-subreddits", key = "#name")
public List<RelatedSubredditDto> getRelatedSubreddits(String name) {
    // Implementation
}
```

## 🚀 **Performance Optimizations**

### **1. Parallel Processing**

```java
@Async
public CompletableFuture<CollectionResponseDto> collectSubredditAsync(String subreddit) {
    return CompletableFuture.supplyAsync(() -> collectSubredditData(subreddit));
}
```

### **2. Batch Processing**

```java
public void collectBatch(List<String> subreddits) {
    subreddits.parallelStream()
        .filter(this::shouldCollect)
        .forEach(this::collectSubredditData);
}
```

### **3. Smart Caching**

- **TTL Strategy:** Popular data cached longer
- **Eviction Policy:** LRU for memory cache
- **Preloading:** Cache popular subreddits on startup

## 📊 **Monitoring and Metrics**

### **Key Metrics**

- **Collection Success Rate:** % of successful collections
- **Response Time:** Average time to collect data
- **Cache Hit Rate:** % of requests served from cache
- **API Usage:** Rate limit utilization
- **Data Freshness:** Age of collected data

### **Monitoring Implementation**

```java
@Component
public class CollectionMetrics {
    private final MeterRegistry meterRegistry;

    public void recordCollection(String subreddit, String status, long duration) {
        Timer.Sample sample = Timer.start(meterRegistry);
        sample.stop(Timer.builder("collection.duration")
            .tag("subreddit", subreddit)
            .tag("status", status)
            .register(meterRegistry));
    }
}
```

## 🔧 **Configuration**

### **Application Properties**

```properties
# Collection Settings
collection.background.enabled=true
collection.background.schedule=0 0 2 * * *
collection.popular.subreddits=programming,javascript,python,java,webdev
collection.cache.ttl.hours=6
collection.rate.limit.reddit=60
collection.rate.limit.pushshift=1000

# Cache Settings
cache.l1.size=1000
cache.l2.ttl.hours=24
cache.l3.ttl.days=7
```

## 🎯 **Benefits of This Strategy**

### **For Users**

- ✅ **Fast response times** for popular subreddits
- ✅ **Fresh data** for new subreddits
- ✅ **Consistent experience** across different searches
- ✅ **No waiting** for data collection on popular items

### **For System**

- ✅ **Efficient API usage** with rate limiting
- ✅ **Scalable architecture** with caching
- ✅ **Cost-effective** data collection
- ✅ **Reliable performance** with monitoring

### **For Development**

- ✅ **Flexible strategy** that can be adjusted
- ✅ **Easy to extend** with new data sources
- ✅ **Well-monitored** with metrics
- ✅ **Configurable** parameters

## 🚀 **Implementation Roadmap**

### **Phase 1: Foundation (Week 1-2)**

- [ ] Implement basic collection strategies
- [ ] Set up rate limiting
- [ ] Create database schema
- [ ] Basic caching implementation

### **Phase 2: Optimization (Week 3-4)**

- [ ] Background collection scheduling
- [ ] Advanced caching strategies
- [ ] Performance monitoring
- [ ] Error handling and retry logic

### **Phase 3: Enhancement (Week 5-6)**

- [ ] Parallel processing
- [ ] Batch collection
- [ ] Advanced metrics
- [ ] Configuration management

### **Phase 4: Production (Week 7-8)**

- [ ] Load testing
- [ ] Performance tuning
- [ ] Production deployment
- [ ] Monitoring and alerting

## 📝 **Conclusion**

The hybrid data collection strategy provides the best balance of:

- **Performance:** Fast response times for users
- **Efficiency:** Optimal use of API resources
- **Scalability:** Can handle growing user base
- **Maintainability:** Clean, well-structured code

This approach ensures that the Map of Reddit provides a smooth user experience while being cost-effective and scalable.
