package com.engine.routing;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.openstreetmap.osmosis.core.container.v0_6.EntityContainer;
import org.openstreetmap.osmosis.core.domain.v0_6.Entity;
import org.openstreetmap.osmosis.core.domain.v0_6.Node;
import org.openstreetmap.osmosis.core.domain.v0_6.Tag;
import org.openstreetmap.osmosis.core.domain.v0_6.Way;
import org.openstreetmap.osmosis.core.domain.v0_6.WayNode;
import org.openstreetmap.osmosis.core.task.v0_6.Sink;

public class OsmMapParser implements Sink {

    private Set<Long> activeNodeSet;
    private final ParsingPhase currentPhase;
    private final Map<Long, Vertex> vertices = new HashMap<>();
    private final List<Edge> edges = new ArrayList<>();

    private final static Set<String> HIGHWAY_VALUE_SET = Set.of("motorway", "trunk", "primary", "secondary", "tertiary", "residential");
    private final static String HIGHWAY = "highway";
    private final static String ONEWAY = "oneway";
    private final static String YES = "yes";

    public OsmMapParser(ParsingPhase phase) {
        this.currentPhase = phase;
        this.activeNodeSet = new HashSet<>();
    }
    
    public OsmMapParser(ParsingPhase phase, Set<Long> preDiscoveredNodes) {
        this.currentPhase = phase;
        this.activeNodeSet = preDiscoveredNodes;
    }

    @Override
    public void initialize(Map<String, Object> arg0) {}

    @Override
    public void complete() {}

    @Override
    public void close() {}

    @Override
    public void process(EntityContainer arg0) {

        Entity entity = arg0.getEntity();

        if (this.currentPhase.equals(ParsingPhase.DISCOVER_ROADS)) {

            boolean isDrivable = false, isOneWay = false;

            if (entity instanceof Way) {
                for (Tag tag : entity.getTags()) {

                    if (tag.getKey().equals(HIGHWAY) && HIGHWAY_VALUE_SET.contains(tag.getValue())) {
                        isDrivable = true;
                    }

                    if (tag.getKey().equals(ONEWAY) && YES.equals(tag.getValue())) {
                        isOneWay = true;
                    }
                }
                
                if (!isDrivable) {
                    return;
                } else if (isOneWay) {
                    getWays(entity, true);
                } else {
                    getWays(entity, false);
                }

            } else {
                return;
            }
        }

        if (this.currentPhase.equals(ParsingPhase.HARVEST_VERTICES)) {
            if (entity instanceof Node) {
                Node node = (Node) entity;
                if (activeNodeSet.contains(node.getId())) {
                    Vertex vertex = new Vertex(node.getId(), node.getLatitude(), node.getLongitude());
                    vertices.put(node.getId(), vertex);
                }
            }
        }
    
        return;
    }

    private void getWays(Entity entity, boolean isOneWay) {
        List<WayNode> ways = ((Way) entity).getWayNodes();
        for (int i = 0; i < ways.size() - 1; i++) {
            WayNode from = ways.get(i);
            WayNode to = ways.get(i + 1);
            activeNodeSet.add(from.getNodeId());
            edges.add(new Edge(from.getNodeId(), to.getNodeId(), 0.0, 0.0));

            if (!isOneWay) {
                edges.add(new Edge(to.getNodeId(), from.getNodeId(), 0.0, 0.0));
            }
        }
        activeNodeSet.add(ways.get(ways.size() - 1).getNodeId());
    }

    public Map<Long, Vertex> getVertices() {
        return vertices;
    }

    public Set<Long> getActiveNodeSet() {
        return activeNodeSet;
    }
    
    public List<Edge> getEdges() {
        return edges;
    }
}
