# Package Structure - Map of Reddit Backend

## Overview

The backend is structured with a microservices-ready architecture, where each package can be easily extracted into its own microservice. Each package contains all necessary components: entities, repositories, services, controllers, DTOs, mappers, and utilities.

## Package Structure

```
com.zeref.mapofreddit/
├── BackendApplication.java
├── common/                          # Shared components across all packages
│   ├── config/
│   │   └── JpaConfig.java
│   ├── dto/
│   │   └── ApiResponse.java
│   ├── entity/
│   │   └── BaseEntity.java
│   ├── exception/
│   │   ├── GlobalExceptionHandler.java
│   │   ├── ResourceNotFoundException.java
│   │   ├── ValidationException.java
│   │   └── RateLimitExceededException.java
│   └── util/
│       └── Constants.java
├── subreddit/                       # Subreddit management
│   ├── entity/
│   │   └── SubredditEntity.java
│   ├── repository/
│   ├── service/
│   ├── controller/
│   ├── dto/
│   ├── mapper/
│   └── util/
├── user/                           # User management
│   ├── entity/
│   │   └── UserEntity.java
│   ├── repository/
│   ├── service/
│   ├── controller/
│   ├── dto/
│   ├── mapper/
│   └── util/
├── content/                        # Content management (posts, comments)
│   ├── entity/
│   │   ├── PostEntity.java
│   │   └── CommentEntity.java
│   ├── repository/
│   ├── service/
│   ├── controller/
│   ├── dto/
│   ├── mapper/
│   └── util/
├── activity/                       # User activity tracking
│   ├── entity/
│   │   └── UserSubredditActivityEntity.java
│   ├── repository/
│   ├── service/
│   ├── controller/
│   ├── dto/
│   ├── mapper/
│   └── util/
├── clustering/                     # Similarity and clustering algorithms
│   ├── entity/
│   │   ├── SubredditSimilarityEntity.java
│   │   └── SubredditClusterEntity.java
│   ├── repository/
│   ├── service/
│   ├── controller/
│   ├── dto/
│   ├── mapper/
│   ├── algorithm/
│   └── util/
├── map/                           # Map positioning and visualization
│   ├── entity/
│   │   └── SubredditPositionEntity.java
│   ├── repository/
│   ├── service/
│   ├── controller/
│   ├── dto/
│   ├── mapper/
│   ├── algorithm/
│   └── util/
├── analytics/                     # Analytics and statistics
│   ├── entity/
│   │   ├── SubredditStatsEntity.java
│   │   └── TrendingSubredditEntity.java
│   ├── repository/
│   ├── service/
│   ├── controller/
│   ├── dto/
│   ├── mapper/
│   └── util/
├── search/                        # Search functionality
│   ├── repository/
│   ├── service/
│   ├── controller/
│   ├── dto/
│   ├── mapper/
│   ├── specification/
│   └── util/
├── ratelimit/                     # Rate limiting and API management
│   ├── entity/
│   │   └── ApiRequestEntity.java
│   ├── repository/
│   ├── service/
│   ├── controller/
│   ├── dto/
│   ├── mapper/
│   └── util/
└── collection/                    # Data collection from external APIs
    ├── service/
    ├── client/
    ├── dto/
    ├── mapper/
    └── util/
```

## Package Responsibilities

### Common Package

**Purpose:** Shared components used across all packages

- **BaseEntity:** Common fields for all entities
- **ApiResponse:** Standardized API response format
- **GlobalExceptionHandler:** Centralized exception handling
- **Constants:** Application-wide constants
- **JpaConfig:** JPA configuration

### Subreddit Package

**Purpose:** Subreddit management and metadata

- **SubredditEntity:** Core subreddit data
- **Repository:** Data access for subreddits
- **Service:** Business logic for subreddit operations
- **Controller:** REST endpoints for subreddit management
- **DTO:** Data transfer objects for subreddit operations

### User Package

**Purpose:** User management and profiles

- **UserEntity:** User data and metadata
- **Repository:** User data access
- **Service:** User business logic
- **Controller:** User-related endpoints

### Content Package

**Purpose:** Posts and comments management

- **PostEntity:** Reddit posts data
- **CommentEntity:** Reddit comments data
- **Repository:** Content data access
- **Service:** Content processing logic

### Activity Package

**Purpose:** User activity tracking and analytics

- **UserSubredditActivityEntity:** User-subreddit interaction data
- **Repository:** Activity data access
- **Service:** Activity calculation and analysis

### Clustering Package

**Purpose:** Similarity calculation and community clustering

- **SubredditSimilarityEntity:** Similarity relationships
- **SubredditClusterEntity:** Cluster assignments
- **Algorithm:** Clustering algorithms (Louvain, DBSCAN)
- **Service:** Similarity and clustering logic

### Map Package

**Purpose:** Map positioning and visualization

- **SubredditPositionEntity:** Map coordinates
- **Algorithm:** Force-directed layout algorithms
- **Service:** Map generation and positioning logic

### Analytics Package

**Purpose:** Statistics and trending analysis

- **SubredditStatsEntity:** Subreddit statistics
- **TrendingSubredditEntity:** Trending data
- **Service:** Analytics calculation and reporting

### Search Package

**Purpose:** Search functionality and discovery

- **Specification:** JPA specifications for complex queries
- **Service:** Search logic and ranking
- **Controller:** Search endpoints

### Rate Limit Package

**Purpose:** API rate limiting and request tracking

- **ApiRequestEntity:** Request tracking data
- **Service:** Rate limiting logic
- **Controller:** Rate limit management

### Collection Package

**Purpose:** External API data collection

- **Client:** External API clients (Reddit, Pushshift)
- **Service:** Data collection orchestration
- **DTO:** External API response mapping

## Microservices Extraction Strategy

### Phase 1: Monolithic Structure

- All packages in single application
- Shared database
- Internal communication via method calls

### Phase 2: Service Separation

- Extract packages to separate modules
- Shared database with schema separation
- Internal communication via internal APIs

### Phase 3: Microservices

- Independent deployments
- Separate databases
- Communication via REST APIs or message queues

## Package Dependencies

```
common ← subreddit, user, content, activity, clustering, map, analytics, search, ratelimit, collection
subreddit ← content, activity, clustering, map, analytics
user ← content, activity
content ← activity
activity ← clustering
clustering ← map
map ← analytics
analytics ← search
search ← ratelimit
collection ← ratelimit
```

## Best Practices Implemented

### 1. Entity Design

- All entities extend `BaseEntity` for common fields
- Proper JPA annotations and relationships
- Lazy loading for performance
- Audit fields (created_at, updated_at)

### 2. Package Structure

- Each package is self-contained
- Clear separation of concerns
- Easy to extract into microservices
- Consistent naming conventions

### 3. Exception Handling

- Centralized exception handling
- Custom exceptions for different scenarios
- Consistent error response format

### 4. API Design

- Standardized response format
- Proper HTTP status codes
- Rate limiting support
- Comprehensive error handling

### 5. Database Design

- Proper indexing strategy
- Materialized views for performance
- Audit trails
- Data integrity constraints

This structure provides a solid foundation for building a scalable, maintainable, and microservices-ready Map of Reddit backend.
