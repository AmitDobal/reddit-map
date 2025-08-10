"use client";

import { useState } from "react";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Separator } from "@/components/ui/separator";
import {
  ChevronDown,
  ChevronRight,
  Users,
  TrendingUp,
  ExternalLink,
  Search,
} from "lucide-react";
import { MapData, SubredditNode, Cluster } from "@/lib/api";

interface ClusterViewProps {
  data: MapData | null;
  onSubredditSelect: (subredditName: string) => void;
  selectedSubreddit?: string | null;
}

interface ClusterGroup {
  cluster: Cluster;
  subreddits: SubredditNode[];
  totalSubscribers: number;
  totalActiveUsers: number;
}

export function ClusterView({
  data,
  onSubredditSelect,
  selectedSubreddit,
}: ClusterViewProps) {
  const [expandedClusters, setExpandedClusters] = useState<Set<number>>(
    new Set()
  );
  const [searchTerm, setSearchTerm] = useState("");

  if (!data) {
    return (
      <Card className="w-full h-full">
        <CardHeader>
          <CardTitle>Cluster View</CardTitle>
        </CardHeader>
        <CardContent>
          <p className="text-muted-foreground text-center">No data available</p>
        </CardContent>
      </Card>
    );
  }

  // Group subreddits by cluster
  const clusterGroups: ClusterGroup[] = data.clusters
    .map((cluster) => {
      const subreddits = data.nodes.filter(
        (node) => node.cluster === cluster.id
      );
      const totalSubscribers = subreddits.reduce(
        (sum, node) => sum + node.subscribers,
        0
      );
      const totalActiveUsers = subreddits.reduce(
        (sum, node) => sum + node.activeUsers,
        0
      );

      return {
        cluster,
        subreddits,
        totalSubscribers,
        totalActiveUsers,
      };
    })
    .sort((a, b) => b.totalSubscribers - a.totalSubscribers);

  // Filter clusters and subreddits based on search
  const filteredGroups = clusterGroups
    .map((group) => ({
      ...group,
      subreddits: group.subreddits.filter((sub) =>
        sub.name.toLowerCase().includes(searchTerm.toLowerCase())
      ),
    }))
    .filter(
      (group) =>
        group.subreddits.length > 0 ||
        group.cluster.name.toLowerCase().includes(searchTerm.toLowerCase())
    );

  const toggleCluster = (clusterId: number) => {
    const newExpanded = new Set(expandedClusters);
    if (newExpanded.has(clusterId)) {
      newExpanded.delete(clusterId);
    } else {
      newExpanded.add(clusterId);
    }
    setExpandedClusters(newExpanded);
  };

  const expandAll = () => {
    setExpandedClusters(new Set(data.clusters.map((c) => c.id)));
  };

  const collapseAll = () => {
    setExpandedClusters(new Set());
  };

  return (
    <Card className="w-full h-full">
      <CardHeader>
        <CardTitle className="flex items-center justify-between">
          <span>Cluster View</span>
          <div className="flex gap-2">
            <Button size="sm" variant="outline" onClick={expandAll}>
              Expand All
            </Button>
            <Button size="sm" variant="outline" onClick={collapseAll}>
              Collapse All
            </Button>
          </div>
        </CardTitle>

        {/* Search */}
        <div className="relative">
          <Search className="absolute left-3 top-1/2 transform -translate-y-1/2 h-4 w-4 text-muted-foreground" />
          <input
            type="text"
            placeholder="Search clusters or subreddits..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            className="w-full pl-10 pr-4 py-2 text-sm border rounded-md bg-background focus:outline-none focus:ring-2 focus:ring-primary"
          />
        </div>
      </CardHeader>

      <CardContent className="space-y-4 max-h-[600px] overflow-y-auto">
        {filteredGroups.length === 0 ? (
          <p className="text-muted-foreground text-center py-8">
            No clusters found matching your search
          </p>
        ) : (
          filteredGroups.map((group) => (
            <div key={group.cluster.id} className="space-y-2">
              {/* Cluster Header */}
              <div
                className="flex items-center justify-between p-3 rounded-lg border cursor-pointer hover:bg-muted/50 transition-colors"
                onClick={() => toggleCluster(group.cluster.id)}>
                <div className="flex items-center gap-3">
                  {expandedClusters.has(group.cluster.id) ? (
                    <ChevronDown className="h-4 w-4" />
                  ) : (
                    <ChevronRight className="h-4 w-4" />
                  )}
                  <div
                    className="w-4 h-4 rounded-full"
                    style={{ backgroundColor: group.cluster.color }}
                  />
                  <div>
                    <h3 className="font-medium">{group.cluster.name}</h3>
                    <p className="text-sm text-muted-foreground">
                      {group.subreddits.length} subreddits
                    </p>
                  </div>
                </div>

                <div className="flex items-center gap-4 text-sm">
                  <div className="flex items-center gap-1">
                    <Users className="h-3 w-3" />
                    <span>{group.totalSubscribers.toLocaleString()}</span>
                  </div>
                  <div className="flex items-center gap-1">
                    <TrendingUp className="h-3 w-3" />
                    <span>{group.totalActiveUsers.toLocaleString()}</span>
                  </div>
                </div>
              </div>

              {/* Subreddits List */}
              {expandedClusters.has(group.cluster.id) && (
                <div className="ml-8 space-y-2">
                  {group.subreddits
                    .sort((a, b) => b.subscribers - a.subscribers)
                    .map((subreddit) => (
                      <div
                        key={subreddit.id}
                        className={`flex items-center justify-between p-2 rounded-md cursor-pointer transition-colors ${
                          selectedSubreddit === subreddit.name
                            ? "bg-primary/10 border border-primary/20"
                            : "hover:bg-muted/50"
                        }`}
                        onClick={() => onSubredditSelect(subreddit.name)}>
                        <div className="flex flex-col">
                          <span className="font-medium text-sm">
                            r/{subreddit.name}
                          </span>
                          <span className="text-xs text-muted-foreground">
                            {subreddit.subscribers.toLocaleString()} subscribers
                          </span>
                        </div>

                        <div className="flex items-center gap-2">
                          <Badge variant="secondary" className="text-xs">
                            {subreddit.activeUsers.toLocaleString()}
                          </Badge>
                          <Button
                            size="sm"
                            variant="ghost"
                            className="h-6 w-6 p-0"
                            onClick={(e) => {
                              e.stopPropagation();
                              window.open(
                                `https://reddit.com/r/${subreddit.name}`,
                                "_blank"
                              );
                            }}>
                            <ExternalLink className="h-3 w-3" />
                          </Button>
                        </div>
                      </div>
                    ))}
                </div>
              )}

              <Separator />
            </div>
          ))
        )}
      </CardContent>
    </Card>
  );
}
