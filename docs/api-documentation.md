# API Documentation - Map of Reddit

## External APIs (Data Sources)

### Reddit Official API

```yaml
Base URL: https://oauth.reddit.com
Rate Limit: 60 requests/minute (authenticated)
Authentication: OAuth2 Client Credentials

Endpoints:
  - GET /subreddits/popular?limit=1000
  - GET /r/{subreddit}/comments.json?limit=100
  - GET /r/{subreddit}/hot.json?limit=100
  - GET /r/{subreddit}/new.json?limit=100
  - GET /user/{username}/overview.json?limit=100
```

### Pushshift API (Historical Data)

```yaml
Base URL: https://api.pushshift.io/reddit
Rate Limit: 1000 requests/minute
Authentication: None required

Endpoints:
  - GET /search/comment/?subreddit={subreddit}&size=1000&sort=desc
  - GET /search/submission/?subreddit={subreddit}&size=1000&sort=desc
  - GET /search/subreddit/?size=1000&sort=subscribers
```

## Internal APIs (Our Backend)

### Data Collection APIs

#### Collect Reddit Subreddits

```http
POST /api/collect/reddit/subreddits
Content-Type: application/json

Response:
{
  "success": true,
  "data": {
    "collected": 1000,
    "updated": 50,
    "new": 950
  }
}
```

#### Collect Subreddit Comments

```http
POST /api/collect/reddit/comments/{subreddit}
Content-Type: application/json

Body:
{
  "limit": 100,
  "timeframe": "day"
}

Response:
{
  "success": true,
  "data": {
    "subreddit": "programming",
    "comments_collected": 100,
    "users_found": 85
  }
}
```

#### Collect Historical Data

```http
POST /api/collect/pushshift/historical/{subreddit}
Content-Type: application/json

Body:
{
  "start_date": "2023-01-01",
  "end_date": "2023-12-31",
  "data_type": "comments"
}

Response:
{
  "success": true,
  "data": {
    "subreddit": "programming",
    "records_collected": 50000,
    "processing_time": "2.5s"
  }
}
```

#### Collection Status

```http
GET /api/collect/status

Response:
{
  "success": true,
  "data": {
    "last_reddit_collection": "2024-01-15T10:30:00Z",
    "last_pushshift_collection": "2024-01-15T02:00:00Z",
    "total_subreddits": 15000,
    "total_comments": 50000000,
    "collection_status": "active"
  }
}
```

### Map Data APIs

#### Full Map Data

```http
GET /api/map/full

Response:
{
  "success": true,
  "data": {
    "subreddits": [
      {
        "id": 1,
        "name": "programming",
        "x": 100.5,
        "y": 200.3,
        "cluster_id": 1,
        "subscribers": 4500000
      }
    ],
    "clusters": [
      {
        "id": 1,
        "name": "Programming & Development",
        "description": "Software development communities"
      }
    ],
    "similarities": [
      {
        "subreddit_a": "programming",
        "subreddit_b": "javascript",
        "similarity": 0.85
      }
    ]
  }
}
```

#### Subreddit Clusters

```http
GET /api/map/clusters

Response:
{
  "success": true,
  "data": {
    "clusters": [
      {
        "id": 1,
        "name": "Programming & Development",
        "subreddit_count": 150,
        "avg_similarity": 0.75
      }
    ]
  }
}
```

#### Map Positions

```http
GET /api/map/positions

Response:
{
  "success": true,
  "data": {
    "positions": [
      {
        "subreddit_id": 1,
        "x": 100.5,
        "y": 200.3,
        "cluster_id": 1
      }
    ]
  }
}
```

#### Trending Subreddits

```http
GET /api/map/trending

Response:
{
  "success": true,
  "data": {
    "trending": [
      {
        "subreddit": "new_tech_trend",
        "growth_percentage": 25.5,
        "trend_score": 0.85
      }
    ]
  }
}
```

### Search & Discovery APIs

#### Search Subreddit

```http
GET /api/search/subreddit?q=programming

Response:
{
  "success": true,
  "data": {
    "results": [
      {
        "name": "programming",
        "display_name": "programming",
        "subscribers": 4500000,
        "similarity_score": 1.0
      },
      {
        "name": "programminghumor",
        "display_name": "ProgrammerHumor",
        "subscribers": 2500000,
        "similarity_score": 0.75
      }
    ]
  }
}
```

#### Autocomplete Search

```http
GET /api/search/autocomplete?q=prog

Response:
{
  "success": true,
  "data": {
    "suggestions": [
      "programming",
      "programminghumor",
      "programmingmemes",
      "programminglanguages"
    ]
  }
}
```

#### Related Subreddits

```http
GET /api/subreddit/{name}/related?limit=20&min_similarity=0.01

Response:
{
  "success": true,
  "data": {
    "subreddit": "programming",
    "related": [
      {
        "name": "javascript",
        "similarity": 0.85,
        "shared_users": 15000,
        "position": {"x": 120, "y": 180}
      },
      {
        "name": "python",
        "similarity": 0.78,
        "shared_users": 12000,
        "position": {"x": 80, "y": 220}
      }
    ]
  }
}
```

#### Subreddit Details

```http
GET /api/subreddit/{name}/details

Response:
{
  "success": true,
  "data": {
    "subreddit": {
      "name": "programming",
      "display_name": "programming",
      "description": "Computer Programming",
      "subscribers": 4500000,
      "active_users": 25000,
      "created_utc": "2008-01-25T00:00:00Z"
    },
    "stats": {
      "total_posts": 500000,
      "total_comments": 5000000,
      "unique_users": 1000000,
      "avg_score": 15.5,
      "growth_rate": 0.05
    },
    "cluster": {
      "id": 1,
      "name": "Programming & Development",
      "confidence": 0.95
    }
  }
}
```

#### Subreddit Similarity

```http
GET /api/subreddit/{name}/similarity?target=javascript

Response:
{
  "success": true,
  "data": {
    "source": "programming",
    "target": "javascript",
    "jaccard_similarity": 0.85,
    "cosine_similarity": 0.82,
    "shared_users": 15000,
    "total_users": 17650,
    "relationship_strength": "strong"
  }
}
```

### Analytics APIs

#### Trending Communities

```http
GET /api/analytics/trending?period=week&limit=20

Response:
{
  "success": true,
  "data": {
    "trending": [
      {
        "subreddit": "new_ai_trend",
        "growth_percentage": 45.2,
        "trend_score": 0.92,
        "period": "week"
      }
    ]
  }
}
```

#### Community Growth

```http
GET /api/analytics/growth?subreddit=programming&period=month

Response:
{
  "success": true,
  "data": {
    "subreddit": "programming",
    "growth_data": [
      {
        "date": "2024-01-01",
        "subscribers": 4400000,
        "growth": 50000
      }
    ],
    "avg_growth_rate": 0.05
  }
}
```

#### User Patterns

```http
GET /api/analytics/user-patterns?subreddit=programming

Response:
{
  "success": true,
  "data": {
    "subreddit": "programming",
    "patterns": {
      "active_hours": [9, 10, 11, 14, 15, 16],
      "peak_days": ["Monday", "Tuesday", "Wednesday"],
      "avg_comments_per_user": 5.2,
      "user_retention_rate": 0.75
    }
  }
}
```

## Error Responses

### Standard Error Format

```json
{
  "success": false,
  "error": {
    "code": "RATE_LIMIT_EXCEEDED",
    "message": "API rate limit exceeded. Try again in 60 seconds.",
    "details": {
      "reset_time": "2024-01-15T10:31:00Z"
    }
  }
}
```

### Common Error Codes

- `RATE_LIMIT_EXCEEDED`: API rate limit reached
- `SUBREDDIT_NOT_FOUND`: Subreddit doesn't exist
- `INVALID_PARAMETERS`: Request parameters are invalid
- `DATA_NOT_AVAILABLE`: Requested data not available
- `PROCESSING_ERROR`: Internal processing error

## Rate Limiting

### Internal API Limits

- **Search APIs**: 100 requests/minute per IP
- **Map Data APIs**: 200 requests/minute per IP
- **Analytics APIs**: 50 requests/minute per IP
- **Collection APIs**: 10 requests/minute per IP

### Headers

```
X-RateLimit-Limit: 100
X-RateLimit-Remaining: 95
X-RateLimit-Reset: 1642248600
```
