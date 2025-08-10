import { apiClient, Subreddit } from "../api";

class SearchService {
  private searchCache = new Map<
    string,
    { data: Subreddit[]; timestamp: number }
  >();
  private readonly CACHE_DURATION = 10 * 60 * 1000; // 10 minutes
  private searchTimeout: NodeJS.Timeout | null = null;

  private isCacheValid(key: string): boolean {
    const cached = this.searchCache.get(key);
    if (!cached) return false;
    return Date.now() - cached.timestamp < this.CACHE_DURATION;
  }

  private getCacheKey(query: string): string {
    return `search:${query.toLowerCase().trim()}`;
  }

  private setCache(key: string, data: Subreddit[]): void {
    this.searchCache.set(key, { data, timestamp: Date.now() });
  }

  private getCache(key: string): Subreddit[] | null {
    const cached = this.searchCache.get(key);
    return cached ? cached.data : null;
  }

  async searchSubreddits(
    query: string,
    forceRefresh = false
  ): Promise<Subreddit[]> {
    const trimmedQuery = query.trim();
    if (!trimmedQuery) {
      return [];
    }

    const cacheKey = this.getCacheKey(trimmedQuery);

    if (!forceRefresh && this.isCacheValid(cacheKey)) {
      const cached = this.getCache(cacheKey);
      if (cached) {
        // console.log(`📦 Using cached search results for "${trimmedQuery}"`);
        return cached;
      }
    }

    try {
      // console.log(`🔍 Searching for "${trimmedQuery}"`);
      const results = await apiClient.searchSubreddits(trimmedQuery);
      this.setCache(cacheKey, results);
      return results;
    } catch (error) {
      console.error(`Search failed for "${trimmedQuery}":`, error);
      throw error;
    }
  }

  async searchSubredditsDebounced(
    query: string,
    delay = 300
  ): Promise<Subreddit[]> {
    return new Promise((resolve, reject) => {
      // Clear existing timeout
      if (this.searchTimeout) {
        clearTimeout(this.searchTimeout);
      }

      // Set new timeout
      this.searchTimeout = setTimeout(async () => {
        try {
          const results = await this.searchSubreddits(query);
          resolve(results);
        } catch (error) {
          reject(error);
        }
      }, delay);
    });
  }

  async getAutocompleteSuggestions(query: string): Promise<string[]> {
    const trimmedQuery = query.trim();
    if (!trimmedQuery || trimmedQuery.length < 2) {
      return [];
    }

    try {
      // console.log(`🔍 Getting autocomplete for "${trimmedQuery}"`);
      return await apiClient.getAutocompleteSuggestions(trimmedQuery);
    } catch (error) {
      console.error(`Autocomplete failed for "${trimmedQuery}":`, error);
      // Return empty array on error to not break the UI
      return [];
    }
  }

  clearSearchCache(): void {
    this.searchCache.clear();
    // console.log("🗑️ Search cache cleared");
  }

  clearSearchCacheForQuery(query: string): void {
    const cacheKey = this.getCacheKey(query);
    this.searchCache.delete(cacheKey);
    // console.log(`🗑️ Search cache cleared for "${query}"`);
  }

  getSearchCacheStats(): { size: number; queries: string[] } {
    return {
      size: this.searchCache.size,
      queries: Array.from(this.searchCache.keys()).map((key) =>
        key.replace("search:", "")
      ),
    };
  }

  // Method to preload common searches
  async preloadCommonSearches(): Promise<void> {
    const commonSearches = [
      "programming",
      "gaming",
      "technology",
      "science",
      "news",
      "entertainment",
      "sports",
      "politics",
    ];

    // console.log("🚀 Preloading common searches...");

    const preloadPromises = commonSearches.map(async (query) => {
      try {
        await this.searchSubreddits(query);
      } catch (error) {
        console.warn(`Failed to preload search for "${query}":`, error);
      }
    });

    await Promise.allSettled(preloadPromises);
    // console.log("✅ Common searches preloaded");
  }
}

export const searchService = new SearchService();
