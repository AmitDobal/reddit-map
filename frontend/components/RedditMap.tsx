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
  fx?: number | null;
  fy?: number | null;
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
  const simulationRef = useRef<d3.Simulation<
    SimulationNode,
    SubredditEdge
  > | null>(null);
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

    console.log("RedditMap useEffect triggered with:", {
      minSubscribers,
      totalNodes: data.nodes.length,
      showLabels,
      selectedCluster,
    });

    const svg = d3.select(svgRef.current);
    const container = svgRef.current.parentElement;
    const width = container?.clientWidth || 800;
    const height = 600;

    // Check if this is the first render
    const isFirstRender = svg.select("g").empty();

    if (isFirstRender) {
      // Clear previous content only on first render
      svg.selectAll("*").remove();

      // Create main group for zoom
      const g = svg.append("g");

      // Create zoom behavior with proper error handling
      const zoomBehavior = d3
        .zoom()
        .scaleExtent([0.1, 8])
        .on("zoom", (event) => {
          // Ensure transform values are valid numbers
          const transform = event.transform;
          if (isNaN(transform.x) || isNaN(transform.y) || isNaN(transform.k)) {
            console.warn("Invalid transform values detected:", transform);
            return;
          }
          g.attr(
            "transform",
            `translate(${transform.x},${transform.y}) scale(${transform.k})`
          );
        });

      // Apply zoom behavior to SVG
      svg.call(zoomBehavior as any);

      // Create groups for edges, nodes, and labels
      g.append("g").attr("class", "edges");
      g.append("g").attr("class", "nodes");
      g.append("g").attr("class", "labels");

      // Create initial force simulation
      const simulation = d3
        .forceSimulation<SimulationNode, SubredditEdge>([])
        .force("charge", d3.forceManyBody().strength(-600))
        .force("center", d3.forceCenter(width / 2, height / 2))
        .force(
          "collision",
          d3.forceCollide<SimulationNode>().radius((d) => (d.size || 10) + 15)
        )
        .alphaDecay(0.02)
        .velocityDecay(0.4);

      simulationRef.current = simulation;
    }

    // Filter nodes based on subscriber count and selected cluster
    const filteredNodes = data.nodes.filter(
      (node) =>
        node.subscribers >= minSubscribers &&
        (selectedCluster === null || node.cluster === selectedCluster)
    );

    console.log("Filtered nodes:", {
      originalCount: data.nodes.length,
      filteredCount: filteredNodes.length,
      minSubscribers,
      selectedCluster,
    });

    // Create a map of filtered node IDs for efficient lookup
    const filteredNodeIds = new Set(filteredNodes.map((n) => n.id));

    const filteredEdges = data.edges.filter((edge) => {
      const sourceExists = filteredNodeIds.has(edge.source);
      const targetExists = filteredNodeIds.has(edge.target);
      return sourceExists && targetExists;
    });

    console.log("Filtered edges:", {
      originalCount: data.edges.length,
      filteredCount: filteredEdges.length,
      sampleEdges: filteredEdges.slice(0, 3).map((e) => ({
        source: e.source,
        target: e.target,
        weight: e.weight,
      })),
    });

    const g = svg.select("g");
    const edgesGroup = g.select(".edges");
    const nodesGroup = g.select(".nodes");
    const labelsGroup = g.select(".labels");

    // Update edges using D3's enter/update/exit pattern
    const edges = edgesGroup
      .selectAll("line")
      .data(filteredEdges, (d: any) => `${d.source}-${d.target}`);

    // Remove edges that no longer exist
    edges.exit().remove();

    // Add new edges
    const edgesEnter = edges
      .enter()
      .append("line")
      .attr("class", "edge")
      .style("stroke", "#94a3b8")
      .style("stroke-width", (d) => Math.max(0.5, d.weight * 3))
      .style("stroke-opacity", 0.4)
      .style("stroke-dasharray", (d) => (d.weight < 0.3 ? "5,5" : "none"));

    // Update existing edges
    edges
      .merge(edgesEnter as any)
      .style("stroke-width", (d) => Math.max(0.5, d.weight * 3))
      .style("stroke-dasharray", (d) => (d.weight < 0.3 ? "5,5" : "none"));

    // Update nodes using D3's enter/update/exit pattern
    const nodes = nodesGroup
      .selectAll("circle")
      .data(filteredNodes as SimulationNode[], (d: any) => d.id);

    // Remove nodes that no longer exist
    nodes.exit().remove();

    // Add new nodes
    const nodesEnter = nodes
      .enter()
      .append("circle")
      .attr("class", "node")
      .attr("r", (d) => Math.min(Math.max(d.size || 10, 8), 25))
      .attr("fill", (d) => getClusterColor(d.cluster, data.clusters))
      .style("cursor", "pointer")
      .style("opacity", 0.8)
      .style("filter", "drop-shadow(0 2px 4px rgba(0,0,0,0.1))")
      .call(
        d3
          .drag<SVGCircleElement, SimulationNode>()
          .on("start", (event, d) => {
            if (!event.active)
              simulationRef.current?.alphaTarget(0.3).restart();
            d.fx = d.x;
            d.fy = d.y;
          })
          .on("drag", (event, d) => {
            d.fx = event.x;
            d.fy = event.y;
          })
          .on("end", (event, d) => {
            if (!event.active) simulationRef.current?.alphaTarget(0);
            d.fx = null;
            d.fy = null;
          })
      )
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

    // Update existing nodes
    const nodesUpdate = nodes
      .merge(nodesEnter as any)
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
      });

    // Update labels using D3's enter/update/exit pattern
    const labels = labelsGroup
      .selectAll("text")
      .data(filteredNodes as SimulationNode[], (d: any) => d.id);

    // Remove labels that no longer exist
    labels.exit().remove();

    // Add new labels
    const labelsEnter = labels
      .enter()
      .append("text")
      .attr("class", "label")
      .text((d) => d.name)
      .style("font-size", "11px")
      .style("font-weight", "600")
      .style("fill", "#374151")
      .style("pointer-events", "none")
      .style("text-anchor", "middle")
      .style("dominant-baseline", "middle")
      .style("text-shadow", "0 1px 2px rgba(255,255,255,0.8)")
      .style("opacity", 0)
      .style("transition", "opacity 0.2s ease-in-out");

    // Update existing labels
    labels.merge(labelsEnter as any).text((d) => d.name);

    // Update the force simulation with new data
    if (simulationRef.current) {
      // Create a map of filtered nodes for efficient lookup
      const filteredNodesMap = new Map(filteredNodes.map((n) => [n.id, n]));

      // Update the simulation with new nodes and edges
      simulationRef.current
        .nodes(filteredNodes as SimulationNode[])
        .force(
          "link",
          d3
            .forceLink<SimulationNode, SubredditEdge>(filteredEdges)
            .id((d) => d.id)
            .distance((d) => {
              const sourceNode =
                typeof d.source === "string"
                  ? filteredNodesMap.get(d.source)
                  : d.source;
              const targetNode =
                typeof d.target === "string"
                  ? filteredNodesMap.get(d.target)
                  : d.target;
              const sourceSize = sourceNode?.size || 10;
              const targetSize = targetNode?.size || 10;
              const baseDistance = 120;
              const weightFactor = 1 - (d.weight || 0.5);
              return (
                baseDistance * weightFactor + (sourceSize + targetSize) * 2
              );
            })
            .strength(0.3)
        )
        .force("cluster", (alpha: number) => {
          const clusters = new Map<
            number,
            { x: number; y: number; count: number }
          >();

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
                const force = alpha * 0.1;
                simNode.vx = (simNode.vx || 0) + (dx / distance) * force;
                simNode.vy = (simNode.vy || 0) + (dy / distance) * force;
              }
            }
          });
        });

      // Update the tick function
      simulationRef.current.on("tick", () => {
        edges
          .merge(edgesEnter as any)
          .attr("x1", (d) => {
            const source =
              typeof d.source === "string"
                ? filteredNodesMap.get(d.source)
                : d.source;
            return (source as SimulationNode)?.x || 0;
          })
          .attr("y1", (d) => {
            const source =
              typeof d.source === "string"
                ? filteredNodesMap.get(d.source)
                : d.source;
            return (source as SimulationNode)?.y || 0;
          })
          .attr("x2", (d) => {
            const target =
              typeof d.target === "string"
                ? filteredNodesMap.get(d.target)
                : d.target;
            return (target as SimulationNode)?.x || 0;
          })
          .attr("y2", (d) => {
            const target =
              typeof d.target === "string"
                ? filteredNodesMap.get(d.target)
                : d.target;
            return (target as SimulationNode)?.y || 0;
          });

        nodesUpdate.attr("cx", (d) => d.x || 0).attr("cy", (d) => d.y || 0);

        labels
          .merge(labelsEnter as any)
          .attr("x", (d) => d.x || 0)
          .attr("y", (d) => (d.y || 0) + (d.size || 10) + 18);
      });

      // Restart the simulation with a gentle alpha to avoid jarring movement
      simulationRef.current.alpha(0.3).restart();
    }

    // Cleanup
    return () => {
      simulationRef.current?.stop();
    };
  }, [
    data,
    selectedNode,
    onNodeClick,
    minSubscribers,
    selectedCluster,
    showTooltip,
    hideTooltip,
    // showLabels is intentionally excluded to prevent recreation of elements
    // Label visibility is handled in a separate useEffect
  ]);

  // Separate effect to handle label visibility changes
  useEffect(() => {
    if (!svgRef.current) return;

    const svg = d3.select(svgRef.current);
    const labels = svg.selectAll(".label");

    // Smoothly transition label visibility
    labels
      .transition()
      .duration(200)
      .style("opacity", showLabels ? 1 : 0);
  }, [showLabels]);

  const handleZoomIn = () => {
    if (!svgRef.current) return;
    const svg = d3.select(svgRef.current);
    const currentTransform = d3.zoomTransform(svgRef.current);

    // Ensure current transform is valid
    if (
      isNaN(currentTransform.x) ||
      isNaN(currentTransform.y) ||
      isNaN(currentTransform.k)
    ) {
      console.warn("Invalid current transform, resetting to identity");
      svg.call(d3.zoom().transform as any, d3.zoomIdentity);
      return;
    }

    const newTransform = currentTransform.scale(currentTransform.k * 1.5);
    svg.call(d3.zoom().transform as any, newTransform);
  };

  const handleZoomOut = () => {
    if (!svgRef.current) return;
    const svg = d3.select(svgRef.current);
    const currentTransform = d3.zoomTransform(svgRef.current);

    // Ensure current transform is valid
    if (
      isNaN(currentTransform.x) ||
      isNaN(currentTransform.y) ||
      isNaN(currentTransform.k)
    ) {
      console.warn("Invalid current transform, resetting to identity");
      svg.call(d3.zoom().transform as any, d3.zoomIdentity);
      return;
    }

    const newTransform = currentTransform.scale(currentTransform.k / 1.5);
    svg.call(d3.zoom().transform as any, newTransform);
  };

  const handleReset = () => {
    if (!svgRef.current) return;
    const svg = d3.select(svgRef.current);
    svg.call(d3.zoom().transform as any, d3.zoomIdentity);
  };

  const handleClusterClick = (clusterId: number) => {
    console.log(
      "Cluster clicked:",
      clusterId,
      "Current selected:",
      selectedCluster
    );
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
          onClick={() => {
            console.log("Toggle filters clicked, current state:", showFilters);
            setShowFilters(!showFilters);
          }}>
          <Filter className="h-4 w-4" />
        </Button>
        <Button
          size="sm"
          variant="outline"
          onClick={() => {
            console.log("Toggle labels clicked, current state:", showLabels);
            setShowLabels(!showLabels);
          }}>
          {showLabels ? (
            <EyeOff className="h-4 w-4" />
          ) : (
            <Eye className="h-4 w-4" />
          )}
        </Button>
        <Button
          size="sm"
          variant="outline"
          onClick={() => {
            console.log("Zoom in clicked");
            handleZoomIn();
          }}>
          <ZoomIn className="h-4 w-4" />
        </Button>
        <Button
          size="sm"
          variant="outline"
          onClick={() => {
            console.log("Zoom out clicked");
            handleZoomOut();
          }}>
          <ZoomOut className="h-4 w-4" />
        </Button>
        <Button
          size="sm"
          variant="outline"
          onClick={() => {
            console.log("Reset clicked");
            handleReset();
          }}>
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
                onValueChange={(value) => {
                  console.log("Slider value changed:", value);
                  setMinSubscribers(value[0]);
                }}
                max={Math.max(1000000, ...data.nodes.map((n) => n.subscribers))}
                min={0}
                step={Math.max(
                  100,
                  Math.floor(
                    Math.max(...data.nodes.map((n) => n.subscribers)) / 1000
                  )
                )}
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
