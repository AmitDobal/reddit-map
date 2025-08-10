"use client";

import { useState, useEffect } from "react";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Separator } from "@/components/ui/separator";
import {
  Loader2,
  Users,
  TrendingUp,
  MessageCircle,
  ExternalLink,
} from "lucide-react";
import {
  apiClient,
  SubredditDetails as SubredditDetailsType,
  RelatedSubreddit,
} from "@/lib/api";

interface SubredditDetailsProps {
  subredditName: string | null;
  onSubredditSelect: (subredditName: string) => void;
}

export function SubredditDetails({
  subredditName,
  onSubredditSelect,
}: SubredditDetailsProps) {
  const [details, setDetails] = useState<SubredditDetailsType | null>(null);
  const [related, setRelated] = useState<RelatedSubreddit[]>([]);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (!subredditName) {
      setDetails(null);
      setRelated([]);
      return;
    }

    const fetchData = async () => {
      setLoading(true);
      try {
        const [detailsData, relatedData] = await Promise.all([
          apiClient.getSubredditDetails(subredditName),
          apiClient.getRelatedSubreddits(subredditName, 10, 0.01),
        ]);
        setDetails(detailsData);
        setRelated(relatedData);
      } catch (error) {
        console.error("Failed to fetch subreddit data:", error);
      } finally {
        setLoading(false);
      }
    };

    fetchData();
  }, [subredditName]);

  if (!subredditName) {
    return (
      <Card className="w-80 h-full">
        <CardHeader>
          <CardTitle>Subreddit Details</CardTitle>
        </CardHeader>
        <CardContent>
          <p className="text-muted-foreground text-center">
            Select a subreddit to view details
          </p>
        </CardContent>
      </Card>
    );
  }

  if (loading) {
    return (
      <Card className="w-80 h-full">
        <CardHeader>
          <CardTitle>Subreddit Details</CardTitle>
        </CardHeader>
        <CardContent className="flex items-center justify-center h-64">
          <div className="flex flex-col items-center gap-4">
            <Loader2 className="h-8 w-8 animate-spin" />
            <p className="text-muted-foreground">Loading...</p>
          </div>
        </CardContent>
      </Card>
    );
  }

  if (!details) {
    return (
      <Card className="w-80 h-full">
        <CardHeader>
          <CardTitle>Subreddit Details</CardTitle>
        </CardHeader>
        <CardContent>
          <p className="text-muted-foreground text-center">
            Failed to load subreddit details
          </p>
        </CardContent>
      </Card>
    );
  }

  return (
    <Card className="w-80 h-full overflow-y-auto">
      <CardHeader>
        <CardTitle className="flex items-center gap-2">
          <span>r/{details.subreddit.name}</span>
          <Badge variant={details.subreddit.isActive ? "default" : "secondary"}>
            {details.subreddit.isActive ? "Active" : "Inactive"}
          </Badge>
        </CardTitle>
        <p className="text-sm text-muted-foreground">
          {details.subreddit.description}
        </p>
      </CardHeader>

      <CardContent className="space-y-6">
        {/* Stats */}
        <div className="space-y-3">
          <h3 className="text-sm font-medium">Statistics</h3>
          <div className="grid grid-cols-2 gap-3">
            <div className="flex items-center gap-2">
              <Users className="h-4 w-4 text-muted-foreground" />
              <div>
                <p className="text-sm font-medium">
                  {details.subreddit.subscribers.toLocaleString()}
                </p>
                <p className="text-xs text-muted-foreground">Subscribers</p>
              </div>
            </div>
            <div className="flex items-center gap-2">
              <TrendingUp className="h-4 w-4 text-muted-foreground" />
              <div>
                <p className="text-sm font-medium">
                  {details.subreddit.activeUsers.toLocaleString()}
                </p>
                <p className="text-xs text-muted-foreground">Active Users</p>
              </div>
            </div>
            <div className="flex items-center gap-2">
              <MessageCircle className="h-4 w-4 text-muted-foreground" />
              <div>
                <p className="text-sm font-medium">
                  {details.stats.totalPosts.toLocaleString()}
                </p>
                <p className="text-xs text-muted-foreground">Total Posts</p>
              </div>
            </div>
            <div className="flex items-center gap-2">
              <MessageCircle className="h-4 w-4 text-muted-foreground" />
              <div>
                <p className="text-sm font-medium">
                  {details.stats.totalComments.toLocaleString()}
                </p>
                <p className="text-xs text-muted-foreground">Total Comments</p>
              </div>
            </div>
          </div>
        </div>

        <Separator />

        {/* Cluster Info */}
        <div className="space-y-3">
          <h3 className="text-sm font-medium">Cluster</h3>
          <div className="space-y-2">
            <Badge variant="outline">{details.cluster.name}</Badge>
            <p className="text-xs text-muted-foreground">
              Confidence: {(details.cluster.confidence * 100).toFixed(1)}%
            </p>
          </div>
        </div>

        <Separator />

        {/* Related Subreddits */}
        <div className="space-y-3">
          <h3 className="text-sm font-medium">Related Subreddits</h3>
          <div className="space-y-2">
            {related.length > 0 ? (
              related.map((relatedSub) => (
                <div
                  key={relatedSub.name}
                  className="flex items-center justify-between p-2 rounded-md hover:bg-muted cursor-pointer transition-colors"
                  onClick={() => onSubredditSelect(relatedSub.name)}>
                  <div className="flex flex-col">
                    <span className="text-sm font-medium">
                      r/{relatedSub.name}
                    </span>
                    <span className="text-xs text-muted-foreground">
                      {(relatedSub.similarity * 100).toFixed(1)}% similar
                    </span>
                  </div>
                  <Badge variant="secondary" className="text-xs">
                    {relatedSub.sharedUsers.toLocaleString()}
                  </Badge>
                </div>
              ))
            ) : (
              <p className="text-sm text-muted-foreground">
                No related subreddits found
              </p>
            )}
          </div>
        </div>

        {/* External Link */}
        <Separator />

        <div className="space-y-3">
          <h3 className="text-sm font-medium">Actions</h3>
          <Button
            variant="outline"
            size="sm"
            className="w-full"
            onClick={() =>
              window.open(
                `https://reddit.com/r/${details.subreddit.name}`,
                "_blank"
              )
            }>
            <ExternalLink className="h-4 w-4 mr-2" />
            View on Reddit
          </Button>
        </div>
      </CardContent>
    </Card>
  );
}
