"use client";

import { useEffect, useRef } from "react";
import * as d3 from "d3";
import { Card } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Loader2, ZoomIn, ZoomOut, RotateCcw } from "lucide-react";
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

  useEffect(() => {
    if (!data || !svgRef.current) return;

    const svg = d3.select(svgRef.current);
    const width = 800;
    const height = 600;

    // Clear previous content
    svg.selectAll("*").remove();

    // Create zoom behavior
    const zoomBehavior = d3
      .zoom()
      .scaleExtent([0.1, 4])
      .on("zoom", (event) => {
        g.attr("transform", event.transform);
      });

    svg.call(
      zoomBehavior as unknown as d3.ZoomBehavior<SVGSVGElement, unknown>
    );

    // Create main group for zoom
    const g = svg.append("g");

    // Create force simulation
    const simulation = d3
      .forceSimulation(data.nodes as SimulationNode[])
      .force(
        "link",
        d3
          .forceLink<SimulationNode, SubredditEdge>(data.edges)
          .id((d) => d.id)
          .distance(100)
          .strength(0.3)
      )
      .force("charge", d3.forceManyBody().strength(-300))
      .force("center", d3.forceCenter(width / 2, height / 2))
      .force(
        "collision",
        d3.forceCollide<SimulationNode>().radius((d) => (d.size || 10) + 5)
      );

    // Create edges
    const edges = g
      .append("g")
      .attr("class", "edges")
      .selectAll("line")
      .data(data.edges)
      .enter()
      .append("line")
      .attr("class", "edge")
      .style("stroke", "#94a3b8")
      .style("stroke-width", (d) => Math.max(1, d.weight * 5))
      .style("stroke-opacity", 0.6);

    // Create nodes
    const nodes = g
      .append("g")
      .attr("class", "nodes")
      .selectAll("circle")
      .data(data.nodes as SimulationNode[])
      .enter()
      .append("circle")
      .attr("class", "node")
      .attr("r", (d) => d.size || 10)
      .attr("fill", (d) => getClusterColor(d.cluster, data.clusters))
      .attr("stroke", (d) => (selectedNode?.id === d.id ? "#3b82f6" : "#fff"))
      .attr("stroke-width", (d) => (selectedNode?.id === d.id ? 3 : 2))
      .style("cursor", "pointer")
      .on("click", (event, d) => onNodeClick(d))
      .on("mouseover", function (event, d) {
        d3.select(this).attr("stroke-width", 4);
        showTooltip(event, d);
      })
      .on("mouseout", function (event, d) {
        d3.select(this).attr("stroke-width", selectedNode?.id === d.id ? 3 : 2);
        hideTooltip();
      });

    // Create labels
    const labels = g
      .append("g")
      .attr("class", "labels")
      .selectAll("text")
      .data(data.nodes as SimulationNode[])
      .enter()
      .append("text")
      .attr("class", "label")
      .text((d) => d.name)
      .style("font-size", "12px")
      .style("font-weight", "500")
      .style("fill", "#374151")
      .style("pointer-events", "none")
      .style("text-anchor", "middle")
      .style("dominant-baseline", "middle");

    // Update positions on simulation tick
    simulation.on("tick", () => {
      edges
        .attr("x1", (d) => {
          const source =
            typeof d.source === "string"
              ? data.nodes.find((n) => n.id === d.source)
              : d.source;
          return (source as SimulationNode)?.x || 0;
        })
        .attr("y1", (d) => {
          const source =
            typeof d.source === "string"
              ? data.nodes.find((n) => n.id === d.source)
              : d.source;
          return (source as SimulationNode)?.y || 0;
        })
        .attr("x2", (d) => {
          const target =
            typeof d.target === "string"
              ? data.nodes.find((n) => n.id === d.target)
              : d.target;
          return (target as SimulationNode)?.x || 0;
        })
        .attr("y2", (d) => {
          const target =
            typeof d.target === "string"
              ? data.nodes.find((n) => n.id === d.target)
              : d.target;
          return (target as SimulationNode)?.y || 0;
        });

      nodes.attr("cx", (d) => d.x || 0).attr("cy", (d) => d.y || 0);

      labels
        .attr("x", (d) => d.x || 0)
        .attr("y", (d) => (d.y || 0) + (d.size || 10) + 15);
    });

    // Cleanup
    return () => {
      simulation.stop();
    };
  }, [data, selectedNode, onNodeClick]);

  const getClusterColor = (clusterId: number, clusters: Cluster[]): string => {
    const cluster = clusters.find((c) => c.id === clusterId);
    return cluster?.color || "#94a3b8";
  };

  const showTooltip = (event: MouseEvent, node: SubredditNode) => {
    const tooltip = d3
      .select("body")
      .append("div")
      .attr("class", "tooltip")
      .style("position", "absolute")
      .style("background", "rgba(0, 0, 0, 0.8)")
      .style("color", "white")
      .style("padding", "8px 12px")
      .style("border-radius", "6px")
      .style("font-size", "12px")
      .style("pointer-events", "none")
      .style("z-index", "1000");

    tooltip.html(`
      <div><strong>r/${node.name}</strong></div>
      <div>${node.subscribers.toLocaleString()} subscribers</div>
      <div>${node.activeUsers.toLocaleString()} active users</div>
    `);

    tooltip
      .style("left", event.pageX + 10 + "px")
      .style("top", event.pageY - 10 + "px");
  };

  const hideTooltip = () => {
    d3.selectAll(".tooltip").remove();
  };

  const handleZoomIn = () => {
    // Zoom functionality will be added later
  };

  const handleZoomOut = () => {
    // Zoom functionality will be added later
  };

  const handleReset = () => {
    // Reset functionality will be added later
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

  return (
    <Card className="relative w-full">
      <div className="absolute top-4 right-4 z-10 flex gap-2">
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

      <svg ref={svgRef} width="800" height="600" className="w-full h-auto" />

      {/* Legend */}
      <div className="absolute bottom-4 left-4 z-10">
        <div className="bg-background/80 backdrop-blur-sm rounded-lg p-3">
          <h4 className="text-sm font-medium mb-2">Clusters</h4>
          <div className="flex flex-wrap gap-2">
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
