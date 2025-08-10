# Map of Reddit - Documentation

## Overview

This documentation covers the complete technical architecture and implementation strategy for building an enhanced version of the Map of Reddit project. The system creates an interactive visualization of Reddit communities by analyzing user activity patterns and community relationships.

## Documentation Structure

### 📊 [Database Schema](./database-schema.md)

Complete database design with all tables, indexes, and relationships needed for the Map of Reddit project.

**Key Components:**

- Core data tables (subreddits, users, comments, posts)
- Processed data tables (similarities, clusters, positions)
- Analytics tables (statistics, trending, rate limiting)
- Performance indexes and materialized views

### 🔌 [API Documentation](./api-documentation.md)

Comprehensive API specifications for both external data sources and internal endpoints.

**Key Components:**

- External APIs (Reddit, Pushshift)
- Internal REST APIs (data collection, map data, search, analytics)
- Error handling and rate limiting
- Response formats and examples

### 📈 [Data Strategy](./data-strategy.md)

Complete data collection, processing, and storage strategy for the project.

**Key Components:**

- Data sources and collection methods
- Processing pipeline (similarity calculation, clustering)
- Storage strategy (PostgreSQL, Redis, file storage)
- Quality assurance and monitoring

### 🔄 [System Flow](./system-flow.md)

Detailed system architecture and data flow from collection to visualization.

**Key Components:**

- Overall system architecture
- Data flow stages
- Real-time update mechanisms
- Error handling and performance optimization

## Quick Start

### 1. Database Setup

```sql
-- Run the schema from database-schema.md
-- Set up PostgreSQL with the provided tables and indexes
```

### 2. API Configuration

```yaml
# Configure external API credentials
reddit:
  client_id: YOUR_REDDIT_CLIENT_ID
  client_secret: YOUR_REDDIT_CLIENT_SECRET

pushshift:
  base_url: https://api.pushshift.io/reddit
```

### 3. Data Collection

```bash
# Start initial data collection
POST /api/collect/reddit/subreddits
POST /api/collect/pushshift/historical/{subreddit}
```

### 4. Map Generation

```bash
# Generate similarity matrix and clusters
# Calculate map positions
# Serve via API endpoints
```

## Core Concepts

### Similarity Calculation

The system uses **Jaccard Similarity** to measure relationships between subreddits:

```
Jaccard(A,B) = |Users in both A and B| / |Users in A OR B|
```

### Clustering Algorithm

Communities are grouped using **Louvain Method** for community detection, creating natural clusters of related subreddits.

### Map Positioning

**Force-directed graph layout** algorithms position subreddits based on their relationships, with similar communities appearing close together.

## Technology Stack

### Backend

- **Spring Boot 3.5** - Main application framework
- **PostgreSQL** - Primary database
- **Redis** - Caching layer
- **Java 21** - Programming language

### Frontend

- **Next.js 15** - React framework
- **TypeScript** - Type safety
- **TailwindCSS** - Styling
- **shadcn/ui** - UI components

### Data Processing

- **Reddit API** - Real-time data
- **Pushshift API** - Historical data
- **Custom algorithms** - Similarity and clustering

## Key Features

### 🗺️ Interactive Map

- Visual representation of Reddit communities
- Zoom, pan, and cluster exploration
- Real-time updates and trending indicators

### 🔍 Advanced Search

- Subreddit search with autocomplete
- Related community discovery
- Similarity-based recommendations

### 📊 Analytics Dashboard

- Community growth trends
- User activity patterns
- Trending subreddits

### ⚡ Real-time Updates

- Live activity indicators
- WebSocket connections
- Incremental data processing

## Performance Considerations

### Scalability

- Horizontal scaling with microservices
- Database read replicas and sharding
- Redis caching for fast access

### Optimization

- Pre-computed similarity matrices
- Materialized views for analytics
- Efficient indexing strategies

### Rate Limiting

- External API rate limit management
- Internal API throttling
- Graceful degradation

## Security & Privacy

### Data Protection

- User data anonymization
- Encrypted storage
- Access control and audit trails

### API Security

- OAuth2 authentication for Reddit API
- Rate limiting and request validation
- Comprehensive error handling

## Monitoring & Maintenance

### Health Checks

- System availability monitoring
- Data quality metrics
- Performance tracking

### Alerting

- Error rate monitoring
- Performance degradation alerts
- Data collection failure notifications

## Development Workflow

### Phase 1: Foundation

1. Set up database schema
2. Implement data collection services
3. Create basic API endpoints

### Phase 2: Core Features

1. Implement similarity calculation
2. Add clustering algorithms
3. Create map positioning logic

### Phase 3: Frontend

1. Build interactive map component
2. Implement search functionality
3. Add real-time updates

### Phase 4: Optimization

1. Performance tuning
2. Advanced analytics
3. User experience improvements

## Contributing

When contributing to this project:

1. Follow the established architecture patterns
2. Maintain data quality standards
3. Implement proper error handling
4. Add comprehensive tests
5. Update documentation

## Support

For technical questions or issues:

- Review the relevant documentation files
- Check the system flow diagrams
- Verify API configurations
- Monitor error logs and metrics

---

This documentation provides a complete technical foundation for building an enhanced Map of Reddit that goes beyond the original project's capabilities while maintaining scalability, performance, and user experience standards.
