"use client";
/* eslint-disable @typescript-eslint/no-explicit-any */

import { useEffect, useRef, useState, useCallback } from "react";
import * as d3 from "d3";
import { Card } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { Slider } from "@/components/ui/slider";
import {
  Loader2,
  ZoomIn,
  ZoomOut,
  RotateCcw,
  Filter,
  Eye,
  EyeOff,
} from "lucide-react";
import { MapData, SubredditNode, SubredditEdge, Cluster } from "@/lib/api";

// Extend SubredditNode to include D3.js simulation properties
interface SimulationNode extends SubredditNode {
  x?: number;
  y?: number;
  vx?: number;
  vy?: number;
}

interface RedditMapProps {
  data: MapData | null;
  loading: boolean;
  onNodeClick: (node: SubredditNode) => void;
  selectedNode?: SubredditNode | null;
}

export function RedditMap({
  data,
  loading,
  onNodeClick,
  selectedNode,
}: RedditMapProps) {
  const svgRef = useRef<SVGSVGElement>(null);
  const [showLabels, setShowLabels] = useState(false);
  const [minSubscribers, setMinSubscribers] = useState(1000);
  const [showFilters, setShowFilters] = useState(false);
  const [selectedCluster, setSelectedCluster] = useState<number | null>(null);

  const getClusterColor = (clusterId: number, clusters: Cluster[]): string => {
    const cluster = clusters.find((c) => c.id === clusterId);
    return cluster?.color || "#94a3b8";
  };

  const showTooltip = useCallback(
    (event: MouseEvent, node: SubredditNode) => {
      const tooltip = d3
        .select("body")
        .append("div")
        .attr("class", "tooltip")
        .style("position", "absolute")
        .style("background", "rgba(0, 0, 0, 0.9)")
        .style("color", "white")
        .style("padding", "12px 16px")
        .style("border-radius", "8px")
        .style("font-size", "13px")
        .style("pointer-events", "none")
        .style("z-index", "1000")
        .style("box-shadow", "0 4px 12px rgba(0,0,0,0.3)")
        .style("border", "1px solid rgba(255,255,255,0.1)");

      const cluster = data?.clusters.find((c) => c.id === node.cluster);

      tooltip.html(`
      <div style="font-weight: 600; margin-bottom: 4px;">r/${node.name}</div>
      <div style="color: #d1d5db; font-size: 11px; margin-bottom: 2px;">
        ${node.subscribers.toLocaleString()} subscribers
      </div>
      <div style="color: #d1d5db; font-size: 11px; margin-bottom: 4px;">
        ${node.activeUsers.toLocaleString()} active users
      </div>
      <div style="color: #10b981; font-size: 11px;">
        ${cluster?.name || "Unknown"} cluster
      </div>
    `);

      tooltip
        .style("left", event.pageX + 15 + "px")
        .style("top", event.pageY - 15 + "px");
    },
    [data]
  );

  const hideTooltip = useCallback(() => {
    d3.selectAll(".tooltip").remove();
  }, []);

  useEffect(() => {
    if (!data || !svgRef.current) return;

    const svg = d3.select(svgRef.current);
    const container = svgRef.current.parentElement;
    const width = container?.clientWidth || 800;
    const height = 600;

    // Clear previous content
    svg.selectAll("*").remove();

    // Filter nodes based on subscriber count
    const filteredNodes = data.nodes.filter(
      (node) => node.subscribers >= minSubscribers
    );
    const filteredEdges = data.edges.filter((edge) => {
      const sourceExists = filteredNodes.some((n) => n.id === edge.source);
      const targetExists = filteredNodes.some((n) => n.id === edge.target);
      return sourceExists && targetExists;
    });

    // Create zoom behavior
    const zoomBehavior = d3
      .zoom()
      .scaleExtent([0.1, 8])
      .on("zoom", (event) => {
        g.attr("transform", event.transform);
      });

    svg.call(
      zoomBehavior as unknown as d3.ZoomBehavior<SVGSVGElement, unknown>
    );

    // Create main group for zoom
    const g = svg.append("g");

    // Enhanced force simulation with better cluster separation
    const simulation = d3
      .forceSimulation(filteredNodes as SimulationNode[])
      .force(
        "link",
        d3
          .forceLink<SimulationNode, SubredditEdge>(filteredEdges)
          .id((d) => d.id)
          .distance((d) => {
            // Dynamic distance based on edge weight and node sizes
            const sourceNode =
              typeof d.source === "string"
                ? filteredNodes.find((n) => n.id === d.source)
                : d.source;
            const targetNode =
              typeof d.target === "string"
                ? filteredNodes.find((n) => n.id === d.target)
                : d.target;
            const sourceSize = sourceNode?.size || 10;
            const targetSize = targetNode?.size || 10;
            const baseDistance = 120; // Reduced for tighter clustering
            const weightFactor = 1 - (d.weight || 0.5);
            return baseDistance * weightFactor + (sourceSize + targetSize) * 2;
          })
          .strength(0.3) // Increased strength for better clustering
      )
      .force("charge", d3.forceManyBody().strength(-600)) // Reduced repulsion
      .force("center", d3.forceCenter(width / 2, height / 2))
      .force(
        "collision",
        d3.forceCollide<SimulationNode>().radius((d) => (d.size || 10) + 15)
      )
      // Add cluster force to group nodes by cluster
      .force("cluster", (alpha: number) => {
        const clusters = new Map<
          number,
          { x: number; y: number; count: number }
        >();

        // Calculate cluster centers
        filteredNodes.forEach((node) => {
          const cluster = clusters.get(node.cluster) || {
            x: 0,
            y: 0,
            count: 0,
          };
          const simNode = node as SimulationNode;
          cluster.x += simNode.x || 0;
          cluster.y += simNode.y || 0;
          cluster.count += 1;
          clusters.set(node.cluster, cluster);
        });

        // Apply cluster force
        filteredNodes.forEach((node) => {
          const cluster = clusters.get(node.cluster);
          if (cluster && cluster.count > 1) {
            const clusterCenterX = cluster.x / cluster.count;
            const clusterCenterY = cluster.y / cluster.count;
            const simNode = node as SimulationNode;
            const dx = clusterCenterX - (simNode.x || 0);
            const dy = clusterCenterY - (simNode.y || 0);
            const distance = Math.sqrt(dx * dx + dy * dy);

            if (distance > 0) {
              const force = alpha * 0.1; // Cluster attraction force
              simNode.vx = (simNode.vx || 0) + (dx / distance) * force;
              simNode.vy = (simNode.vy || 0) + (dy / distance) * force;
            }
          }
        });
      });

    // Create edges with improved styling
    const edges = g
      .append("g")
      .attr("class", "edges")
      .selectAll("line")
      .data(filteredEdges)
      .enter()
      .append("line")
      .attr("class", "edge")
      .style("stroke", "#94a3b8")
      .style("stroke-width", (d) => Math.max(0.5, d.weight * 3))
      .style("stroke-opacity", 0.4)
      .style("stroke-dasharray", (d) => (d.weight < 0.3 ? "5,5" : "none"));

    // Create nodes with enhanced cluster styling
    const nodes = g
      .append("g")
      .attr("class", "nodes")
      .selectAll("circle")
      .data(filteredNodes as SimulationNode[])
      .enter()
      .append("circle")
      .attr("class", "node")
      .attr("r", (d) => Math.min(Math.max(d.size || 10, 8), 25))
      .attr("fill", (d) => getClusterColor(d.cluster, data.clusters))
      .attr("stroke", (d) => {
        if (selectedNode?.id === d.id) return "#3b82f6";
        if (selectedCluster === d.cluster) return "#10b981";
        return "#fff";
      })
      .attr("stroke-width", (d) => {
        if (selectedNode?.id === d.id) return 4;
        if (selectedCluster === d.cluster) return 3;
        return 2;
      })
      .style("cursor", "pointer")
      .style("opacity", 0.8)
      .style("filter", "drop-shadow(0 2px 4px rgba(0,0,0,0.1))")
      .style("filter", "drop-shadow(0 2px 4px rgba(0,0,0,0.1))")
      .on("click", (event, d) => onNodeClick(d))
      .on("mouseover", function (event, d) {
        d3.select(this)
          .attr("stroke-width", 5)
          .style("filter", "drop-shadow(0 4px 8px rgba(0,0,0,0.2))");
        showTooltip(event, d);
      })
      .on("mouseout", function (event, d) {
        const strokeWidth =
          selectedNode?.id === d.id ? 4 : selectedCluster === d.cluster ? 3 : 2;
        d3.select(this)
          .attr("stroke-width", strokeWidth)
          .style("filter", "drop-shadow(0 2px 4px rgba(0,0,0,0.1))");
        hideTooltip();
      });

    // Create labels with conditional rendering
    const labels = g
      .append("g")
      .attr("class", "labels")
      .selectAll("text")
      .data(filteredNodes as SimulationNode[])
      .enter()
      .append("text")
      .attr("class", "label")
      .text((d) => (showLabels ? d.name : ""))
      .style("font-size", "11px")
      .style("font-weight", "600")
      .style("fill", "#374151")
      .style("pointer-events", "none")
      .style("text-anchor", "middle")
      .style("dominant-baseline", "middle")
      .style("text-shadow", "0 1px 2px rgba(255,255,255,0.8)");

    // Update positions on simulation tick
    simulation.on("tick", () => {
      edges
        .attr("x1", (d) => {
          const source =
            typeof d.source === "string"
              ? filteredNodes.find((n) => n.id === d.source)
              : d.source;
          return (source as SimulationNode)?.x || 0;
        })
        .attr("y1", (d) => {
          const source =
            typeof d.source === "string"
              ? filteredNodes.find((n) => n.id === d.source)
              : d.source;
          return (source as SimulationNode)?.y || 0;
        })
        .attr("x2", (d) => {
          const target =
            typeof d.target === "string"
              ? filteredNodes.find((n) => n.id === d.target)
              : d.target;
          return (target as SimulationNode)?.x || 0;
        })
        .attr("y2", (d) => {
          const target =
            typeof d.target === "string"
              ? filteredNodes.find((n) => n.id === d.target)
              : d.target;
          return (target as SimulationNode)?.y || 0;
        });

      nodes.attr("cx", (d) => d.x || 0).attr("cy", (d) => d.y || 0);

      labels
        .attr("x", (d) => d.x || 0)
        .attr("y", (d) => (d.y || 0) + (d.size || 10) + 18);
    });

    // Cleanup
    return () => {
      simulation.stop();
    };
  }, [
    data,
    selectedNode,
    onNodeClick,
    showLabels,
    minSubscribers,
    selectedCluster,
    showTooltip,
    hideTooltip,
  ]);

  const handleZoomIn = () => {
    const svg = d3.select(svgRef.current);
    const currentTransform = d3.zoomTransform(svg.node()!);
    svg
      .transition()
      .duration(300)
      .call(
        d3.zoom().transform as any,
        currentTransform.scale(currentTransform.k * 1.5)
      );
  };

  const handleZoomOut = () => {
    const svg = d3.select(svgRef.current);
    const currentTransform = d3.zoomTransform(svg.node()!);
    svg
      .transition()
      .duration(300)
      .call(
        d3.zoom().transform as any,
        currentTransform.scale(currentTransform.k / 1.5)
      );
  };

  const handleReset = () => {
    const svg = d3.select(svgRef.current);
    svg
      .transition()
      .duration(300)
      .call(d3.zoom().transform as any, d3.zoomIdentity);
  };

  const handleClusterClick = (clusterId: number) => {
    setSelectedCluster(selectedCluster === clusterId ? null : clusterId);
  };

  if (loading) {
    return (
      <Card className="w-full h-[600px] flex items-center justify-center">
        <div className="flex flex-col items-center gap-4">
          <Loader2 className="h-8 w-8 animate-spin" />
          <p className="text-muted-foreground">Loading map data...</p>
        </div>
      </Card>
    );
  }

  if (!data) {
    return (
      <Card className="w-full h-[600px] flex items-center justify-center">
        <div className="text-center">
          <p className="text-muted-foreground">No map data available</p>
          <p className="text-sm text-muted-foreground">
            Try searching for a subreddit
          </p>
        </div>
      </Card>
    );
  }

  if (!data.nodes || data.nodes.length === 0) {
    return (
      <Card className="w-full h-[600px] flex items-center justify-center">
        <div className="text-center">
          <p className="text-muted-foreground">No subreddit nodes found</p>
          <p className="text-sm text-muted-foreground">
            The map data contains no nodes to display
          </p>
        </div>
      </Card>
    );
  }

  const filteredNodes = data.nodes.filter(
    (node) => node.subscribers >= minSubscribers
  );

  return (
    <Card className="relative w-full">
      {/* Controls */}
      <div className="absolute top-4 right-4 z-10 flex gap-2">
        <Button
          size="sm"
          variant="outline"
          onClick={() => setShowFilters(!showFilters)}>
          <Filter className="h-4 w-4" />
        </Button>
        <Button
          size="sm"
          variant="outline"
          onClick={() => setShowLabels(!showLabels)}>
          {showLabels ? (
            <EyeOff className="h-4 w-4" />
          ) : (
            <Eye className="h-4 w-4" />
          )}
        </Button>
        <Button size="sm" variant="outline" onClick={handleZoomIn}>
          <ZoomIn className="h-4 w-4" />
        </Button>
        <Button size="sm" variant="outline" onClick={handleZoomOut}>
          <ZoomOut className="h-4 w-4" />
        </Button>
        <Button size="sm" variant="outline" onClick={handleReset}>
          <RotateCcw className="h-4 w-4" />
        </Button>
      </div>

      {/* Filters Panel */}
      {showFilters && (
        <div className="absolute top-16 right-4 z-10 bg-background/95 backdrop-blur-sm rounded-lg p-4 border shadow-lg min-w-64">
          <h4 className="text-sm font-medium mb-3">Filters</h4>

          <div className="space-y-4">
            <div>
              <label className="text-xs text-muted-foreground mb-2 block">
                Min Subscribers: {minSubscribers.toLocaleString()}
              </label>
              <Slider
                value={[minSubscribers]}
                onValueChange={(value) => setMinSubscribers(value[0])}
                max={1000000}
                min={0}
                step={1000}
                className="w-full"
              />
            </div>

            <div>
              <label className="text-xs text-muted-foreground mb-2 block">
                Clusters
              </label>
              <div className="space-y-2 max-h-32 overflow-y-auto">
                {data.clusters.map((cluster) => (
                  <div
                    key={cluster.id}
                    className="flex items-center gap-2 cursor-pointer p-1 rounded hover:bg-muted"
                    onClick={() => handleClusterClick(cluster.id)}>
                    <div
                      className="w-3 h-3 rounded-full"
                      style={{ backgroundColor: cluster.color }}
                    />
                    <span className="text-xs flex-1">{cluster.name}</span>
                    <Badge variant="secondary" className="text-xs">
                      {
                        filteredNodes.filter((n) => n.cluster === cluster.id)
                          .length
                      }
                    </Badge>
                  </div>
                ))}
              </div>
            </div>

            <div className="text-xs text-muted-foreground">
              Showing {filteredNodes.length} of {data.nodes.length} subreddits
            </div>
          </div>
        </div>
      )}

      <svg
        ref={svgRef}
        width="100%"
        height="600"
        className="w-full h-[600px]"
      />

      {/* Legend */}
      <div className="absolute bottom-4 left-4 z-10">
        <div className="bg-background/90 backdrop-blur-sm rounded-lg p-3 border shadow-lg">
          <h4 className="text-sm font-medium mb-2">Clusters</h4>
          <div className="flex flex-wrap gap-2 max-w-48">
            {data.clusters.map((cluster) => (
              <div key={cluster.id} className="flex items-center gap-1">
                <div
                  className="w-3 h-3 rounded-full"
                  style={{ backgroundColor: cluster.color }}
                />
                <span className="text-xs">{cluster.name}</span>
              </div>
            ))}
          </div>
        </div>
      </div>
    </Card>
  );
}
