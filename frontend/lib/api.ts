import axios, { AxiosInstance, AxiosResponse } from "axios";

const API_BASE_URL = "http://localhost:8081/api";

export interface ApiResponse<T> {
  success: boolean;
  data: T;
  error: string | null;
}

export interface SubredditNode {
  id: string;
  name: string;
  subscribers: number;
  activeUsers: number;
  cluster: number;
  position: { x: number; y: number };
  size: number;
}

export interface SubredditEdge {
  source: string;
  target: string;
  similarity: number;
  weight: number;
  sharedUsers: number;
}

export interface Cluster {
  id: number;
  name: string;
  subreddits: string[];
  size: number;
  totalSubscribers: number;
  color: string;
  confidence: number;
}

export interface MapData {
  nodes: SubredditNode[];
  edges: SubredditEdge[];
  clusters: Cluster[];
}

export interface Subreddit {
  name: string;
  displayName: string;
  description: string;
  subscribers: number;
  activeUsers: number;
  isActive: boolean;
}

export interface RelatedSubreddit {
  name: string;
  similarity: number;
  sharedUsers: number;
  position: { x: number; y: number };
}

export interface SubredditDetails {
  subreddit: Subreddit;
  stats: {
    totalPosts: number;
    totalComments: number;
    uniqueUsers: number;
    avgScore: number;
    growthRate: number;
  };
  cluster: {
    id: number;
    name: string;
    confidence: number;
  };
}

// Create axios instance with default configuration
const createApiInstance = (): AxiosInstance => {
  const instance = axios.create({
    baseURL: API_BASE_URL,
    timeout: 1000000000, // 100 seconds timeout
    headers: {
      "Content-Type": "application/json",
    },
  });

  // Request interceptor for logging and authentication
  instance.interceptors.request.use(
    (config) => {
      // console.log(
      //   `🚀 API Request: ${config.method?.toUpperCase()} ${config.url}`
      // );
      return config;
    },
    (error) => {
      console.error("❌ Request Error:", error);
      return Promise.reject(error);
    }
  );

  // Response interceptor for error handling and logging
  instance.interceptors.response.use(
    (response: AxiosResponse<ApiResponse<unknown>>) => {
      //    console.log(`✅ API Response: ${response.status} ${response.config.url}`);
      return response;
    },
    (error) => {
      console.error("❌ Response Error:", {
        status: error.response?.status,
        statusText: error.response?.statusText,
        url: error.config?.url,
        message: error.message,
      });

      // Handle specific error cases
      if (error.response?.status === 404) {
        throw new Error("Resource not found");
      } else if (error.response?.status === 500) {
        throw new Error("Internal server error");
      } else if (error.code === "ECONNABORTED") {
        throw new Error("Request timeout");
      } else if (!error.response) {
        throw new Error("Network error - please check your connection");
      } else {
        throw new Error(
          `API request failed: ${error.response.status} ${error.response.statusText}`
        );
      }
    }
  );

  return instance;
};

class ApiClient {
  private api: AxiosInstance;

  constructor() {
    this.api = createApiInstance();
  }

  // Search APIs
  async searchSubreddits(query: string): Promise<Subreddit[]> {
    try {
      const response = await this.api.get<ApiResponse<Subreddit[]>>(
        `/search/subreddit?q=${encodeURIComponent(query)}`
      );
      return response.data.data;
    } catch (error) {
      console.error("Search subreddits failed:", error);
      throw error;
    }
  }

  async getAutocompleteSuggestions(query: string): Promise<string[]> {
    try {
      const response = await this.api.get<ApiResponse<string[]>>(
        `/search/autocomplete?q=${encodeURIComponent(query)}`
      );
      return response.data.data;
    } catch (error) {
      console.error("Autocomplete failed:", error);
      throw error;
    }
  }

  // Map APIs
  async getFullMapData(): Promise<MapData> {
    try {
      const response = await this.api.get<ApiResponse<MapData>>("/map/full");
      return response.data.data;
    } catch (error) {
      console.error("Get full map data failed:", error);
      throw error;
    }
  }

  async getSubredditMapData(
    subredditName: string,
    limit = 20,
    minSimilarity = 0.01
  ): Promise<MapData> {
    try {
      const response = await this.api.get<ApiResponse<MapData>>(
        `/map/subreddit/${subredditName}`,
        {
          params: {
            limit,
            minSimilarity,
          },
        }
      );
      return response.data.data;
    } catch (error) {
      console.error("Get subreddit map data failed:", error);
      throw error;
    }
  }

  async getMapClusters(): Promise<Cluster[]> {
    try {
      const response = await this.api.get<ApiResponse<Cluster[]>>(
        "/map/clusters"
      );
      return response.data.data;
    } catch (error) {
      console.error("Get map clusters failed:", error);
      throw error;
    }
  }

  // Subreddit APIs
  async getSubredditDetails(name: string): Promise<SubredditDetails> {
    try {
      const response = await this.api.get<ApiResponse<SubredditDetails>>(
        `/subreddit/${name}/details`
      );
      return response.data.data;
    } catch (error) {
      console.error("Get subreddit details failed:", error);
      throw error;
    }
  }

  async getRelatedSubreddits(
    name: string,
    limit = 20,
    minSimilarity = 0.01
  ): Promise<RelatedSubreddit[]> {
    try {
      const response = await this.api.get<ApiResponse<RelatedSubreddit[]>>(
        `/subreddit/${name}/related`,
        {
          params: {
            limit,
            minSimilarity,
          },
        }
      );
      return response.data.data;
    } catch (error) {
      console.error("Get related subreddits failed:", error);
      throw error;
    }
  }

  // Utility method to check API health
  async checkHealth(): Promise<boolean> {
    try {
      await this.api.get("/health");
      return true;
    } catch (error) {
      console.error("Health check failed:", error);
      return false;
    }
  }

  // Method to update base URL (useful for different environments)
  updateBaseURL(newBaseURL: string): void {
    this.api.defaults.baseURL = newBaseURL;
  }
}

export const apiClient = new ApiClient();
