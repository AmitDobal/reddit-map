# Database Schema - Map of Reddit

## Core Data Tables

### Subreddits

```sql
CREATE TABLE subreddits (
    id SERIAL PRIMARY KEY,
    name VARCHAR(100) UNIQUE NOT NULL,
    display_name VARCHAR(100),
    description TEXT,
    subscribers INTEGER,
    active_users INTEGER,
    created_utc TIMESTAMP,
    last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    is_active BOOLEAN DEFAULT TRUE
);
```

### Users

```sql
CREATE TABLE users (
    id SERIAL PRIMARY KEY,
    username VARCHAR(100) UNIQUE NOT NULL,
    karma INTEGER DEFAULT 0,
    created_utc TIMESTAMP,
    last_activity TIMESTAMP,
    is_deleted BOOLEAN DEFAULT FALSE
);
```

### Comments

```sql
CREATE TABLE comments (
    id VARCHAR(20) PRIMARY KEY,
    subreddit_id INTEGER REFERENCES subreddits(id),
    user_id INTEGER REFERENCES users(id),
    body TEXT,
    score INTEGER DEFAULT 0,
    created_utc TIMESTAMP,
    parent_id VARCHAR(20),
    link_id VARCHAR(20),
    is_deleted BOOLEAN DEFAULT FALSE
);
```

### Posts

```sql
CREATE TABLE posts (
    id VARCHAR(20) PRIMARY KEY,
    subreddit_id INTEGER REFERENCES subreddits(id),
    user_id INTEGER REFERENCES users(id),
    title TEXT,
    body TEXT,
    score INTEGER DEFAULT 0,
    created_utc TIMESTAMP,
    num_comments INTEGER DEFAULT 0,
    is_deleted BOOLEAN DEFAULT FALSE
);
```

## Processed Data Tables

### User-Subreddit Activity

```sql
CREATE TABLE user_subreddit_activity (
    id SERIAL PRIMARY KEY,
    user_id INTEGER REFERENCES users(id),
    subreddit_id INTEGER REFERENCES subreddits(id),
    comment_count INTEGER DEFAULT 0,
    post_count INTEGER DEFAULT 0,
    total_score INTEGER DEFAULT 0,
    first_activity TIMESTAMP,
    last_activity TIMESTAMP,
    UNIQUE(user_id, subreddit_id)
);
```

### Subreddit Similarities

```sql
CREATE TABLE subreddit_similarities (
    id SERIAL PRIMARY KEY,
    subreddit_a_id INTEGER REFERENCES subreddits(id),
    subreddit_b_id INTEGER REFERENCES subreddits(id),
    jaccard_similarity FLOAT,
    cosine_similarity FLOAT,
    shared_users INTEGER,
    total_users INTEGER,
    last_calculated TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(subreddit_a_id, subreddit_b_id)
);
```

### Subreddit Clusters

```sql
CREATE TABLE subreddit_clusters (
    id SERIAL PRIMARY KEY,
    cluster_id INTEGER,
    subreddit_id INTEGER REFERENCES subreddits(id),
    cluster_name VARCHAR(200),
    cluster_description TEXT,
    confidence_score FLOAT,
    UNIQUE(subreddit_id)
);
```

### Map Positions

```sql
CREATE TABLE subreddit_positions (
    id SERIAL PRIMARY KEY,
    subreddit_id INTEGER REFERENCES subreddits(id),
    x_coordinate FLOAT,
    y_coordinate FLOAT,
    z_coordinate FLOAT,
    cluster_id INTEGER,
    last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(subreddit_id)
);
```

## Analytics Tables

### Subreddit Statistics

```sql
CREATE TABLE subreddit_stats (
    id SERIAL PRIMARY KEY,
    subreddit_id INTEGER REFERENCES subreddits(id),
    total_posts INTEGER DEFAULT 0,
    total_comments INTEGER DEFAULT 0,
    unique_users INTEGER DEFAULT 0,
    avg_score FLOAT DEFAULT 0,
    growth_rate FLOAT DEFAULT 0,
    engagement_rate FLOAT DEFAULT 0,
    last_calculated TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(subreddit_id)
);
```

### Trending Subreddits

```sql
CREATE TABLE trending_subreddits (
    id SERIAL PRIMARY KEY,
    subreddit_id INTEGER REFERENCES subreddits(id),
    trend_score FLOAT,
    growth_percentage FLOAT,
    period_start TIMESTAMP,
    period_end TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

### API Rate Limiting

```sql
CREATE TABLE api_requests (
    id SERIAL PRIMARY KEY,
    api_name VARCHAR(50),
    endpoint VARCHAR(200),
    request_count INTEGER DEFAULT 0,
    last_request TIMESTAMP,
    rate_limit_reset TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

## Critical Indexes

```sql
-- Performance indexes
CREATE INDEX idx_user_subreddit_user ON user_subreddit_activity(user_id);
CREATE INDEX idx_user_subreddit_subreddit ON user_subreddit_activity(subreddit_id);
CREATE INDEX idx_similarities_a ON subreddit_similarities(subreddit_a_id);
CREATE INDEX idx_similarities_b ON subreddit_similarities(subreddit_b_id);
CREATE INDEX idx_similarities_score ON subreddit_similarities(jaccard_similarity);
CREATE INDEX idx_comments_subreddit ON comments(subreddit_id);
CREATE INDEX idx_comments_user ON comments(user_id);
CREATE INDEX idx_comments_created ON comments(created_utc);
CREATE INDEX idx_posts_subreddit ON posts(subreddit_id);
CREATE INDEX idx_posts_created ON posts(created_utc);
```

## Materialized Views

```sql
-- Pre-computed subreddit statistics
CREATE MATERIALIZED VIEW subreddit_summary AS
SELECT
    s.id,
    s.name,
    s.subscribers,
    COUNT(DISTINCT usa.user_id) as unique_users,
    SUM(usa.comment_count) as total_comments,
    AVG(usa.comment_count) as avg_comments_per_user
FROM subreddits s
LEFT JOIN user_subreddit_activity usa ON s.id = usa.subreddit_id
GROUP BY s.id, s.name, s.subscribers;

-- Refresh materialized view
REFRESH MATERIALIZED VIEW subreddit_summary;
```
