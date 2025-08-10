# Frontend Data Flow Guide - Map of Reddit

## 🎯 **Overview**

This document explains how data flows from the backend APIs to the frontend to display the interactive Map of Reddit visualization.

## 🔄 **Complete Data Flow Architecture**

```
Frontend (Next.js) ←→ Backend APIs ←→ Data Collection ←→ External APIs (Reddit/Pushshift)
     ↓                    ↓                    ↓                    ↓
Interactive Map    RESTful Endpoints    Strategy Pattern    Real-time Data
```

## 📊 **Data Flow Steps**

### **Step 1: User Search**

```
User types "saas" → Frontend calls /api/search/subreddit?q=saas
```

### **Step 2: Backend Search Processing**

```
SearchController → SubredditService → Database + Real-time Collection
```

### **Step 3: Data Collection (if needed)**

```
CollectionService → RedditApiStrategy/PushshiftApiStrategy → External APIs
```

### **Step 4: Data Storage & Processing**

```
Database Storage → Similarity Calculation → Clustering → Position Calculation
```

### **Step 5: Response to Frontend**

```
Map Data → JSON Response → Frontend Visualization
```

## 🛠️ **API Endpoints for Frontend**

### **1. Search & Discovery**

#### **Search Subreddits**

```http
GET /api/search/subreddit?q=saas
```

**Response:**

```json
{
  "success": true,
  "data": [
    {
      "name": "saas",
      "displayName": "SaaS",
      "description": "Software as a Service discussions",
      "subscribers": 15000,
      "activeUsers": 250,
      "similarityScore": 1.0
    },
    {
      "name": "startups",
      "displayName": "startups",
      "description": "Startup community",
      "subscribers": 500000,
      "activeUsers": 5000,
      "similarityScore": 0.75
    }
  ]
}
```

#### **Autocomplete Search**

```http
GET /api/search/autocomplete?q=saa
```

**Response:**

```json
{
  "success": true,
  "data": ["saas", "saasstartups", "saasgrowth"]
}
```

### **2. Subreddit Details**

#### **Get Subreddit Details**

```http
GET /api/subreddit/saas/details
```

**Response:**

```json
{
  "success": true,
  "data": {
    "subreddit": {
      "name": "saas",
      "displayName": "SaaS",
      "description": "Software as a Service discussions",
      "subscribers": 15000,
      "activeUsers": 250,
      "createdUtc": "2020-01-15T10:30:00"
    },
    "stats": {
      "totalPosts": 5000,
      "totalComments": 25000,
      "uniqueUsers": 8000,
      "avgScore": 12.5,
      "growthRate": 0.08
    },
    "cluster": {
      "id": 3,
      "name": "Business & Technology",
      "confidence": 0.92
    }
  }
}
```

### **3. Related Subreddits**

#### **Get Related Subreddits**

```http
GET /api/subreddit/saas/related?limit=20&minSimilarity=0.01
```

**Response:**

```json
{
  "success": true,
  "data": [
    {
      "name": "startups",
      "similarity": 0.85,
      "sharedUsers": 5000,
      "position": { "x": 120.5, "y": 180.3 }
    },
    {
      "name": "entrepreneur",
      "similarity": 0.78,
      "sharedUsers": 3500,
      "position": { "x": 85.2, "y": 220.1 }
    }
  ]
}
```

### **4. Map Data**

#### **Get Full Map Data**

```http
GET /api/map/full
```

**Response:**

```json
{
  "success": true,
  "data": {
    "nodes": [
      {
        "id": "saas",
        "name": "SaaS",
        "subscribers": 15000,
        "cluster": 3,
        "position": { "x": 100, "y": 150 },
        "size": 15
      },
      {
        "id": "startups",
        "name": "startups",
        "subscribers": 500000,
        "cluster": 3,
        "position": { "x": 120, "y": 180 },
        "size": 50
      }
    ],
    "edges": [
      {
        "source": "saas",
        "target": "startups",
        "similarity": 0.85,
        "weight": 0.85
      }
    ],
    "clusters": [
      {
        "id": 3,
        "name": "Business & Technology",
        "color": "#3B82F6",
        "subreddits": ["saas", "startups", "entrepreneur"]
      }
    ]
  }
}
```

#### **Get Subreddit Clusters**

```http
GET /api/map/clusters
```

**Response:**

```json
{
  "success": true,
  "data": [
    {
      "id": 1,
      "name": "Programming & Development",
      "color": "#10B981",
      "subredditCount": 150,
      "totalSubscribers": 5000000
    },
    {
      "id": 2,
      "name": "Gaming & Entertainment",
      "color": "#F59E0B",
      "subredditCount": 200,
      "totalSubscribers": 8000000
    },
    {
      "id": 3,
      "name": "Business & Technology",
      "color": "#3B82F6",
      "subredditCount": 100,
      "totalSubscribers": 3000000
    }
  ]
}
```

### **5. Analytics**

#### **Get Trending Subreddits**

```http
GET /api/analytics/trending
```

**Response:**

```json
{
  "success": true,
  "data": [
    {
      "name": "saas",
      "growthRate": 0.15,
      "trendingScore": 0.92,
      "weeklyGrowth": 1200
    },
    {
      "name": "ai",
      "growthRate": 0.12,
      "trendingScore": 0.88,
      "weeklyGrowth": 800
    }
  ]
}
```

## 🎨 **Frontend Implementation Guide**

### **1. Search Component**

```typescript
// components/SearchBar.tsx
import { useState } from "react";
import { searchSubreddits, getAutocompleteSuggestions } from "@/lib/api";

export default function SearchBar() {
  const [query, setQuery] = useState("");
  const [results, setResults] = useState([]);
  const [suggestions, setSuggestions] = useState([]);

  const handleSearch = async (searchQuery: string) => {
    try {
      const response = await searchSubreddits(searchQuery);
      setResults(response.data);
    } catch (error) {
      console.error("Search failed:", error);
    }
  };

  const handleAutocomplete = async (partialQuery: string) => {
    if (partialQuery.length >= 2) {
      try {
        const response = await getAutocompleteSuggestions(partialQuery);
        setSuggestions(response.data);
      } catch (error) {
        console.error("Autocomplete failed:", error);
      }
    }
  };

  return (
    <div className="search-container">
      <input
        type="text"
        value={query}
        onChange={(e) => {
          setQuery(e.target.value);
          handleAutocomplete(e.target.value);
        }}
        onKeyPress={(e) => e.key === "Enter" && handleSearch(query)}
        placeholder="Search subreddits..."
        className="search-input"
      />
      {suggestions.length > 0 && (
        <div className="suggestions">
          {suggestions.map((suggestion) => (
            <div key={suggestion} onClick={() => handleSearch(suggestion)}>
              {suggestion}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
```

### **2. Map Visualization Component**

```typescript
// components/RedditMap.tsx
import { useEffect, useState } from "react";
import { getFullMapData } from "@/lib/api";
import * as d3 from "d3";

export default function RedditMap() {
  const [mapData, setMapData] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    loadMapData();
  }, []);

  const loadMapData = async () => {
    try {
      setLoading(true);
      const response = await getFullMapData();
      setMapData(response.data);
      renderMap(response.data);
    } catch (error) {
      console.error("Failed to load map data:", error);
    } finally {
      setLoading(false);
    }
  };

  const renderMap = (data) => {
    // D3.js visualization logic
    const svg = d3.select("#map-container");

    // Create force simulation
    const simulation = d3
      .forceSimulation(data.nodes)
      .force(
        "link",
        d3.forceLink(data.edges).id((d) => d.id)
      )
      .force("charge", d3.forceManyBody().strength(-100))
      .force("center", d3.forceCenter(400, 300));

    // Render nodes
    const nodes = svg
      .selectAll(".node")
      .data(data.nodes)
      .enter()
      .append("circle")
      .attr("class", "node")
      .attr("r", (d) => d.size)
      .attr("fill", (d) => getClusterColor(d.cluster));

    // Render edges
    const edges = svg
      .selectAll(".edge")
      .data(data.edges)
      .enter()
      .append("line")
      .attr("class", "edge")
      .style("stroke-width", (d) => d.weight * 3);
  };

  if (loading) return <div>Loading map...</div>;

  return (
    <div className="map-container">
      <svg id="map-container" width="800" height="600"></svg>
    </div>
  );
}
```

### **3. Subreddit Details Component**

```typescript
// components/SubredditDetails.tsx
import { useState, useEffect } from "react";
import { getSubredditDetails, getRelatedSubreddits } from "@/lib/api";

export default function SubredditDetails({ subredditName }) {
  const [details, setDetails] = useState(null);
  const [related, setRelated] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (subredditName) {
      loadSubredditData();
    }
  }, [subredditName]);

  const loadSubredditData = async () => {
    try {
      setLoading(true);
      const [detailsResponse, relatedResponse] = await Promise.all([
        getSubredditDetails(subredditName),
        getRelatedSubreddits(subredditName),
      ]);

      setDetails(detailsResponse.data);
      setRelated(relatedResponse.data);
    } catch (error) {
      console.error("Failed to load subreddit data:", error);
    } finally {
      setLoading(false);
    }
  };

  if (loading) return <div>Loading...</div>;
  if (!details) return <div>Subreddit not found</div>;

  return (
    <div className="subreddit-details">
      <h2>{details.subreddit.displayName}</h2>
      <p>{details.subreddit.description}</p>

      <div className="stats">
        <div className="stat">
          <span className="label">Subscribers:</span>
          <span className="value">
            {details.subreddit.subscribers.toLocaleString()}
          </span>
        </div>
        <div className="stat">
          <span className="label">Active Users:</span>
          <span className="value">
            {details.subreddit.activeUsers.toLocaleString()}
          </span>
        </div>
      </div>

      <div className="related-subreddits">
        <h3>Related Subreddits</h3>
        <div className="related-list">
          {related.map((relatedSub) => (
            <div key={relatedSub.name} className="related-item">
              <span className="name">r/{relatedSub.name}</span>
              <span className="similarity">
                {Math.round(relatedSub.similarity * 100)}% similar
              </span>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
```

### **4. API Client**

```typescript
// lib/api.ts
const API_BASE_URL = "http://localhost:8081/api";

export const apiClient = {
  async get(endpoint: string) {
    const response = await fetch(`${API_BASE_URL}${endpoint}`);
    if (!response.ok) {
      throw new Error(`API request failed: ${response.statusText}`);
    }
    return response.json();
  },

  async post(endpoint: string, data: any) {
    const response = await fetch(`${API_BASE_URL}${endpoint}`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify(data),
    });
    if (!response.ok) {
      throw new Error(`API request failed: ${response.statusText}`);
    }
    return response.json();
  },
};

// Search APIs
export const searchSubreddits = (query: string) =>
  apiClient.get(`/search/subreddit?q=${encodeURIComponent(query)}`);

export const getAutocompleteSuggestions = (query: string) =>
  apiClient.get(`/search/autocomplete?q=${encodeURIComponent(query)}`);

// Subreddit APIs
export const getSubredditDetails = (name: string) =>
  apiClient.get(`/subreddit/${name}/details`);

export const getRelatedSubreddits = (
  name: string,
  limit = 20,
  minSimilarity = 0.01
) =>
  apiClient.get(
    `/subreddit/${name}/related?limit=${limit}&minSimilarity=${minSimilarity}`
  );

// Map APIs
export const getFullMapData = () => apiClient.get("/map/full");

export const getSubredditClusters = () => apiClient.get("/map/clusters");

// Analytics APIs
export const getTrendingSubreddits = () => apiClient.get("/analytics/trending");
```

## 🔧 **Backend Implementation Status**

### **✅ Implemented**

- ✅ **Search Controller** - Basic search functionality
- ✅ **Subreddit Controller** - CRUD operations
- ✅ **Collection Service** - Data collection from external APIs
- ✅ **API Documentation** - Swagger documentation
- ✅ **Error Handling** - Global exception handling

### **🚧 Partially Implemented**

- 🚧 **Search Service** - Basic search, missing hybrid strategy
- 🚧 **Map Controller** - Placeholder implementations
- 🚧 **Analytics Controller** - Placeholder implementations

### **❌ Missing**

- ❌ **Clustering Service** - Subreddit clustering algorithm
- ❌ **Similarity Service** - Jaccard/Cosine similarity calculation
- ❌ **Position Service** - Force-directed graph layout
- ❌ **Map Data Service** - Complete map data generation

## 🚀 **Next Steps to Complete the Data Flow**

### **1. Implement Hybrid Search Strategy**

```java
// Update SubredditService.searchSubreddits()
public List<SubredditDto> searchSubreddits(String query) {
    // 1. Search database first
    List<SubredditEntity> existingResults = subredditRepository.searchByNameOrDescription(query);

    // 2. If no results, trigger real-time collection
    if (existingResults.isEmpty()) {
        try {
            CollectionRequestDto request = new CollectionRequestDto();
            request.setLimit(50);
            request.setDataType("subreddits");

            CollectionResponseDto response = collectionService.collectOnDemand(query, request);

            if ("completed".equals(response.getStatus())) {
                // Re-search database after collection
                existingResults = subredditRepository.searchByNameOrDescription(query);
            }
        } catch (Exception e) {
            log.error("Error during search collection for: {}", query, e);
        }
    }

    return existingResults.stream()
            .map(subredditMapper::toDto)
            .collect(Collectors.toList());
}
```

### **2. Implement Map Data Generation**

```java
// Create MapDataService
@Service
public class MapDataService {

    public MapDataDto generateFullMapData() {
        // 1. Get all active subreddits
        List<SubredditEntity> subreddits = subredditRepository.findByIsActiveTrue();

        // 2. Calculate similarities
        List<SimilarityEdge> edges = similarityService.calculateSimilarities(subreddits);

        // 3. Perform clustering
        List<Cluster> clusters = clusteringService.clusterSubreddits(subreddits);

        // 4. Calculate positions
        List<Position> positions = positionService.calculatePositions(subreddits, edges);

        return MapDataDto.builder()
                .nodes(convertToNodes(subreddits, positions, clusters))
                .edges(convertToEdges(edges))
                .clusters(convertToClusters(clusters))
                .build();
    }
}
```

### **3. Implement Similarity Calculation**

```java
// Create SimilarityService
@Service
public class SimilarityService {

    public float calculateJaccardSimilarity(SubredditEntity sub1, SubredditEntity sub2) {
        Set<String> users1 = getUserSet(sub1);
        Set<String> users2 = getUserSet(sub2);

        Set<String> intersection = new HashSet<>(users1);
        intersection.retainAll(users2);

        Set<String> union = new HashSet<>(users1);
        union.addAll(users2);

        return (float) intersection.size() / union.size();
    }
}
```

## 📊 **Expected Frontend Experience**

### **User Journey:**

1. **User visits** the Map of Reddit website
2. **User searches** for "saas" in the search bar
3. **Backend triggers** real-time data collection if needed
4. **Frontend displays** search results with subreddit cards
5. **User clicks** on a subreddit to see details
6. **Frontend shows** detailed view with related subreddits
7. **User explores** the interactive map visualization
8. **Map shows** subreddits as nodes with similarity edges

### **Visual Elements:**

- **Search Bar** - Autocomplete with suggestions
- **Results Grid** - Subreddit cards with basic info
- **Interactive Map** - Force-directed graph visualization
- **Details Panel** - Subreddit statistics and related subreddits
- **Cluster Legend** - Color-coded subreddit categories

## 🎯 **Conclusion**

The complete data flow from backend to frontend involves:

1. **User Interaction** → Frontend components
2. **API Calls** → Backend controllers
3. **Business Logic** → Service layer
4. **Data Collection** → External APIs (Reddit/Pushshift)
5. **Data Processing** → Similarity calculation, clustering, positioning
6. **Response** → JSON data back to frontend
7. **Visualization** → Interactive map and UI components

The current implementation has the foundation in place, but needs the missing services (clustering, similarity, positioning) to provide the complete map experience.
