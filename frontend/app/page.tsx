"use client";

import { useState, useEffect } from "react";
import { SearchBar } from "@/components/SearchBar";
import { RedditMap } from "@/components/RedditMap";
import { ClusterView } from "@/components/ClusterView";
import { SubredditDetails } from "@/components/SubredditDetails";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Globe, Network, TrendingUp, Grid3X3, GitBranch } from "lucide-react";
import { MapData, SubredditNode, Subreddit } from "@/lib/api";
import { mapService } from "@/lib/services/MapService";
import { searchService } from "@/lib/services/SearchService";
import { ErrorBoundary } from "@/components/ErrorBoundary";

export default function HomePage() {
  const [mapData, setMapData] = useState<MapData | null>(null);
  const [loading, setLoading] = useState(false);
  const [selectedNode, setSelectedNode] = useState<SubredditNode | null>(null);
  const [selectedSubreddit, setSelectedSubreddit] = useState<string | null>(
    null
  );
  const [viewMode, setViewMode] = useState<"full" | "focused">("full");
  const [displayMode, setDisplayMode] = useState<"map" | "clusters">("map");

  // Load initial full map data
  useEffect(() => {
    loadFullMapData();
  }, []);

  const loadFullMapData = async () => {
    // console.log("🔄 Starting to load full map data...");
    setLoading(true);
    try {
      // console.log("📡 Calling mapService.getFullMapData()...");
      const data = await mapService.getFullMapData();
      // console.log("✅ Received map data:", data);
      console.log(
        "🎨 Clusters:",
        data?.clusters?.map((c) => ({
          id: c.id,
          name: c.name,
          color: c.color,
          size: c.size,
          subreddits: c.subreddits.length,
        }))
      );
      // console.log("🔍 Setting map data state...");
      setMapData(data);
      setViewMode("full");
      setSelectedNode(null);
      setSelectedSubreddit(null);
      // console.log("✅ State updated, mapData should now be:", data);
    } catch (error) {
      console.error("❌ Failed to load full map data:", error);
      console.error("Error details:", {
        message: error instanceof Error ? error.message : String(error),
        stack: error instanceof Error ? error.stack : undefined,
        response: (error as { response?: { data?: unknown } })?.response?.data,
      });
    } finally {
      setLoading(false);
    }
  };

  const loadSubredditMapData = async (subredditName: string) => {
    setLoading(true);
    try {
      const data = await mapService.getSubredditMapData(
        subredditName,
        20,
        0.01
      );
      setMapData(data);
      setViewMode("focused");
      setSelectedSubreddit(subredditName);

      // Find and select the main subreddit node
      const mainNode = data.nodes.find((node) => node.id === subredditName);
      setSelectedNode(mainNode || null);
    } catch (error) {
      console.error("Failed to load subreddit map data:", error);
    } finally {
      setLoading(false);
    }
  };

  const handleSearch = async (query: string) => {
    try {
      const results = await searchService.searchSubreddits(query);
      if (results.length > 0) {
        await loadSubredditMapData(results[0].name);
      }
    } catch (error) {
      console.error("Search failed:", error);
    }
  };

  const handleSubredditSelect = (subreddit: Subreddit) => {
    loadSubredditMapData(subreddit.name);
  };

  const handleNodeClick = (node: SubredditNode) => {
    setSelectedNode(node);
    setSelectedSubreddit(node.id);
  };

  const handleSubredditSelectFromDetails = (subredditName: string) => {
    loadSubredditMapData(subredditName);
  };

  const handleBackToFullMap = () => {
    loadFullMapData();
  };

  return (
    <ErrorBoundary>
      <div className="min-h-screen bg-background">
        {/* Header */}
        <header className="border-b bg-background/95 backdrop-blur supports-[backdrop-filter]:bg-background/60">
          <div className="container mx-auto px-4 py-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-3">
                <Globe className="h-8 w-8 text-primary" />
                <div>
                  <h1 className="text-2xl font-bold">Map of Reddit</h1>
                  <p className="text-sm text-muted-foreground">
                    Explore the Reddit community network
                  </p>
                </div>
              </div>

              <div className="flex items-center gap-4">
                <SearchBar
                  onSearch={handleSearch}
                  onSubredditSelect={handleSubredditSelect}
                  placeholder="Search subreddits..."
                />

                <div className="flex items-center gap-2">
                  <Button
                    variant={displayMode === "map" ? "default" : "outline"}
                    size="sm"
                    onClick={() => setDisplayMode("map")}>
                    <GitBranch className="h-4 w-4 mr-2" />
                    Network
                  </Button>
                  <Button
                    variant={displayMode === "clusters" ? "default" : "outline"}
                    size="sm"
                    onClick={() => setDisplayMode("clusters")}>
                    <Grid3X3 className="h-4 w-4 mr-2" />
                    Clusters
                  </Button>
                  {viewMode === "focused" && (
                    <Button variant="outline" onClick={handleBackToFullMap}>
                      <Network className="h-4 w-4 mr-2" />
                      Full Map
                    </Button>
                  )}
                </div>
              </div>
            </div>
          </div>
        </header>

        {/* Main Content */}
        <main className="container mx-auto px-4 py-6">
          <div className="flex gap-6">
            {/* Main Content Section */}
            <div className="flex-1">
              <div className="mb-4">
                <div className="flex items-center justify-between">
                  <div>
                    <h2 className="text-xl font-semibold">
                      {displayMode === "map"
                        ? viewMode === "full"
                          ? "Reddit Community Network"
                          : `Network around r/${selectedSubreddit}`
                        : "Subreddit Clusters"}
                    </h2>
                    <p className="text-sm text-muted-foreground">
                      {displayMode === "map"
                        ? viewMode === "full"
                          ? "Interactive visualization of subreddit relationships"
                          : "Similar subreddits and connections"
                        : "Browse subreddits organized by thematic clusters"}
                    </p>
                  </div>

                  {mapData && (
                    <div className="flex items-center gap-4 text-sm text-muted-foreground">
                      <div className="flex items-center gap-1">
                        <div className="w-2 h-2 bg-primary rounded-full"></div>
                        <span>{mapData?.nodes?.length} subreddits</span>
                      </div>
                      {displayMode === "map" && (
                        <div className="flex items-center gap-1">
                          <div className="w-2 h-2 bg-muted-foreground rounded-full"></div>
                          <span>{mapData?.edges?.length} connections</span>
                        </div>
                      )}
                      <div className="flex items-center gap-1">
                        <div className="w-2 h-2 bg-secondary rounded-full"></div>
                        <span>{mapData?.clusters?.length} clusters</span>
                      </div>
                    </div>
                  )}
                </div>
              </div>

              {displayMode === "map" ? (
                <RedditMap
                  data={mapData}
                  loading={loading}
                  onNodeClick={handleNodeClick}
                  selectedNode={selectedNode}
                />
              ) : (
                <ClusterView
                  data={mapData}
                  onSubredditSelect={handleSubredditSelectFromDetails}
                  selectedSubreddit={selectedSubreddit}
                />
              )}
            </div>

            {/* Sidebar */}
            <div className="w-80">
              <SubredditDetails
                subredditName={selectedSubreddit}
                onSubredditSelect={handleSubredditSelectFromDetails}
              />
            </div>
          </div>

          {/* Stats Section */}
          {mapData && (
            <div className="mt-8">
              <h3 className="text-lg font-semibold mb-4">Network Statistics</h3>
              <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
                <Card>
                  <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
                    <CardTitle className="text-sm font-medium">
                      Total Subreddits
                    </CardTitle>
                    <Network className="h-4 w-4 text-muted-foreground" />
                  </CardHeader>
                  <CardContent>
                    <div className="text-2xl font-bold">
                      {mapData?.nodes?.length}
                    </div>
                    <p className="text-xs text-muted-foreground">
                      Active communities in the network
                    </p>
                  </CardContent>
                </Card>

                <Card>
                  <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
                    <CardTitle className="text-sm font-medium">
                      Total Connections
                    </CardTitle>
                    <TrendingUp className="h-4 w-4 text-muted-foreground" />
                  </CardHeader>
                  <CardContent>
                    <div className="text-2xl font-bold">
                      {mapData?.edges?.length}
                    </div>
                    <p className="text-xs text-muted-foreground">
                      Similarity relationships
                    </p>
                  </CardContent>
                </Card>

                <Card>
                  <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
                    <CardTitle className="text-sm font-medium">
                      Community Clusters
                    </CardTitle>
                    <Globe className="h-4 w-4 text-muted-foreground" />
                  </CardHeader>
                  <CardContent>
                    <div className="text-2xl font-bold">
                      {mapData?.clusters?.length}
                    </div>
                    <p className="text-xs text-muted-foreground">
                      Thematic groups
                    </p>
                  </CardContent>
                </Card>
              </div>
            </div>
          )}
        </main>
      </div>
    </ErrorBoundary>
  );
}
