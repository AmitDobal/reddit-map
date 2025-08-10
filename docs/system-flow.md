# System Flow - Map of Reddit

## Overall System Architecture

```
External APIs → Data Collection → Processing Pipeline → Database → API Layer → Frontend
     ↓              ↓                ↓              ↓         ↓         ↓
  Reddit API   Collection Service  Similarity   PostgreSQL  REST APIs  React App
  Pushshift    Rate Limiting       Clustering   Redis Cache  WebSocket  Map Viz
```

## Data Flow Stages

### Stage 1: Data Collection

```yaml
Input Sources:
  - Reddit API: Real-time subreddit data
  - Pushshift API: Historical comment/post data

Collection Process: 1. Rate limit checking
  2. API authentication
  3. Data fetching
  4. Response parsing
  5. Data validation
  6. Database storage

Output:
  - Raw subreddit data
  - User activity records
  - Comment/post archives
```

### Stage 2: Data Processing

```yaml
Processing Steps: 1. User Activity Matrix Creation
  - Aggregate user-subreddit interactions
  - Calculate activity metrics
  - Build relationship matrix

  2. Similarity Calculation
  - Jaccard similarity computation
  - Cosine similarity calculation
  - Threshold filtering

  3. Clustering Algorithm
  - Community detection
  - Cluster assignment
  - Confidence scoring

  4. Map Positioning
  - Force-directed layout
  - Coordinate calculation
  - Cluster positioning

Output:
  - Similarity matrix
  - Cluster assignments
  - Map coordinates
```

### Stage 3: Data Storage

```yaml
Storage Layers:
  - PostgreSQL: Structured data
  - Redis: Cache layer
  - File Storage: Raw data

Data Organization:
  - Core entities (subreddits, users, comments)
  - Processed data (similarities, clusters, positions)
  - Analytics (trends, statistics, insights)
```

### Stage 4: API Serving

```yaml
API Endpoints:
  - Map data endpoints
  - Search and discovery
  - Analytics and insights
  - Real-time updates

Response Types:
  - JSON data responses
  - WebSocket streams
  - File downloads
```

### Stage 5: Frontend Visualization

```yaml
Frontend Components:
  - Interactive map
  - Search interface
  - Analytics dashboard
  - Real-time updates

User Interactions:
  - Subreddit search
  - Map navigation
  - Cluster exploration
  - Data filtering
```

## Detailed Flow Diagrams

### Data Collection Flow

```
Start → Check Rate Limits → Authenticate API → Fetch Data → Parse Response
  ↓           ↓                ↓              ↓            ↓
Validate → Clean Data → Store in DB → Update Metrics → Log Activity
  ↓           ↓              ↓              ↓            ↓
Success/Error Response → Update Status → Schedule Next Run
```

### Similarity Calculation Flow

```
User Activity Data → Build Matrix → Calculate Jaccard → Filter Threshold
      ↓                ↓              ↓              ↓
Store Similarities → Update Cache → Trigger Clustering → Log Results
```

### Search Flow

```
User Query → Validate Input → Search Database → Calculate Relevance
    ↓            ↓              ↓              ↓
Format Results → Apply Filters → Sort Results → Return Response
```

### Map Generation Flow

```
Similarity Data → Clustering Algorithm → Force Layout → Position Calculation
      ↓                ↓              ↓              ↓
Store Positions → Update Cache → Generate JSON → Serve to Frontend
```

## Real-time Update Flow

### Incremental Updates

```yaml
Trigger:
  - New Reddit activity
  - Scheduled collection
  - Manual refresh

Process: 1. Collect new data
  2. Update user activity matrix
  3. Recalculate affected similarities
  4. Update cluster assignments
  5. Adjust map positions
  6. Notify frontend

Frequency:
  - Every 5 minutes (automatic)
  - On-demand (manual)
```

### WebSocket Updates

```yaml
Connection:
  - Frontend connects to WebSocket
  - Server maintains connection
  - Real-time data streaming

Updates:
  - New subreddit activity
  - Trending communities
  - Map position changes
  - Search result updates
```

## Error Handling Flow

### API Failures

```yaml
Detection:
  - HTTP error codes
  - Timeout responses
  - Rate limit exceeded

Handling: 1. Log error details
  2. Retry with exponential backoff
  3. Fallback to cached data
  4. Notify monitoring system
  5. Schedule retry

Recovery:
  - Automatic retry after delay
  - Manual intervention if needed
  - Data consistency checks
```

### Data Processing Errors

```yaml
Detection:
  - Invalid data formats
  - Processing timeouts
  - Memory constraints

Handling: 1. Validate input data
  2. Skip problematic records
  3. Log error details
  4. Continue processing
  5. Generate error report

Recovery:
  - Re-process failed records
  - Data quality checks
  - Manual review if needed
```

## Performance Optimization Flow

### Caching Strategy

```yaml
Cache Levels:
  - L1: Application memory
  - L2: Redis distributed cache
  - L3: Database query cache

Cache Keys:
  - Similarity scores
  - Map positions
  - Search results
  - Analytics data

TTL Strategy:
  - Similarity data: 1 hour
  - Map positions: 24 hours
  - Search results: 15 minutes
  - Analytics: 1 week
```

### Query Optimization

```yaml
Database:
  - Index optimization
  - Query tuning
  - Connection pooling
  - Read replicas

Application:
  - Async processing
  - Batch operations
  - Connection reuse
  - Memory management
```

## Monitoring Flow

### Health Checks

```yaml
System Health:
  - API availability
  - Database connectivity
  - Cache performance
  - Processing pipeline

Data Health:
  - Collection success rate
  - Data freshness
  - Quality metrics
  - Processing accuracy

Performance:
  - Response times
  - Throughput
  - Error rates
  - Resource usage
```

### Alerting

```yaml
Triggers:
  - High error rates
  - Performance degradation
  - Data quality issues
  - System failures

Actions:
  - Email notifications
  - Slack alerts
  - PagerDuty escalation
  - Auto-recovery attempts
```

## Security Flow

### Authentication

```yaml
API Access:
  - OAuth2 for Reddit API
  - API keys for internal APIs
  - Rate limiting per user
  - Request logging

Data Protection:
  - User data anonymization
  - Encrypted storage
  - Access control
  - Audit trails
```

### Rate Limiting

```yaml
External APIs:
  - Reddit: 60 req/min
  - Pushshift: 1000 req/min

Internal APIs:
  - Search: 100 req/min
  - Map data: 200 req/min
  - Analytics: 50 req/min

Implementation:
  - Token bucket algorithm
  - Per-IP limiting
  - Graceful degradation
```

This system flow ensures reliable, scalable, and efficient data processing from collection to visualization while maintaining performance and security standards.
