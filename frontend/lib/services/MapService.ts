import { apiClient, MapData, Cluster } from "../api";

class MapService {
  private cache = new Map<string, { data: unknown; timestamp: number }>();
  private readonly CACHE_DURATION = 5 * 60 * 1000; // 5 minutes

  private isCacheValid(key: string): boolean {
    const cached = this.cache.get(key);
    if (!cached) return false;
    return Date.now() - cached.timestamp < this.CACHE_DURATION;
  }

  private getCacheKey(method: string, params: unknown): string {
    return `${method}:${JSON.stringify(params)}`;
  }

  private setCache(key: string, data: unknown): void {
    this.cache.set(key, { data, timestamp: Date.now() });
  }

  private getCache<T>(key: string): T | null {
    const cached = this.cache.get(key);
    return cached ? (cached.data as T) : null;
  }

  async getFullMapData(forceRefresh = false): Promise<MapData> {
    // console.log(
    //   "🔍 MapService.getFullMapData called with forceRefresh:",
    //   forceRefresh
    // );
    const cacheKey = this.getCacheKey("fullMap", {});

    if (!forceRefresh && this.isCacheValid(cacheKey)) {
      const cached = this.getCache<MapData>(cacheKey);
      if (cached) {
        // console.log("📦 Using cached full map data");
        return cached;
      }
    }

    try {
      // console.log("🌐 Fetching full map data from API...");
      const data = await apiClient.getFullMapData();
      //  console.log("📊 Received data from API:", data);
      this.setCache(cacheKey, data);
      return data;
    } catch (error) {
      console.error("❌ Failed to fetch full map data:", error);
      if (error instanceof Error) {
        console.error("Error details:", {
          message: error.message,
          stack: error.stack,
        });
      }
      throw error;
    }
  }

  async getSubredditMapData(
    subredditName: string,
    limit = 20,
    minSimilarity = 0.01,
    forceRefresh = false
  ): Promise<MapData> {
    const cacheKey = this.getCacheKey("subredditMap", {
      subredditName,
      limit,
      minSimilarity,
    });

    if (!forceRefresh && this.isCacheValid(cacheKey)) {
      const cached = this.getCache<MapData>(cacheKey);
      if (cached) {
        // console.log(`📦 Using cached map data for r/${subredditName}`);
        return cached;
      }
    }

    try {
      // console.log(`🌐 Fetching map data for r/${subredditName}`);
      const data = await apiClient.getSubredditMapData(
        subredditName,
        limit,
        minSimilarity
      );
      this.setCache(cacheKey, data);
      return data;
    } catch (error) {
      console.error(`Failed to fetch map data for r/${subredditName}:`, error);
      throw error;
    }
  }

  async getMapClusters(forceRefresh = false): Promise<Cluster[]> {
    const cacheKey = this.getCacheKey("clusters", {});

    if (!forceRefresh && this.isCacheValid(cacheKey)) {
      const cached = this.getCache<Cluster[]>(cacheKey);
      if (cached) {
        // console.log("📦 Using cached clusters data");
        return cached;
      }
    }

    try {
      // console.log("🌐 Fetching clusters data from API");
      const data = await apiClient.getMapClusters();
      this.setCache(cacheKey, data);
      return data;
    } catch (error) {
      console.error("Failed to fetch clusters data:", error);
      throw error;
    }
  }

  clearCache(): void {
    this.cache.clear();
    // console.log("🗑️ Cache cleared");
  }

  clearCacheForSubreddit(subredditName: string): void {
    const keysToDelete: string[] = [];
    for (const key of this.cache.keys()) {
      if (key.includes(subredditName)) {
        keysToDelete.push(key);
      }
    }
    keysToDelete.forEach((key) => this.cache.delete(key));
    // console.log(`🗑️ Cache cleared for r/${subredditName}`);
  }

  getCacheStats(): { size: number; keys: string[] } {
    return {
      size: this.cache.size,
      keys: Array.from(this.cache.keys()),
    };
  }
}

export const mapService = new MapService();
