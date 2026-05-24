package com.engine.routing;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.openstreetmap.osmosis.core.container.v0_6.EntityContainer;
import org.openstreetmap.osmosis.core.domain.v0_6.Entity;
import org.openstreetmap.osmosis.core.domain.v0_6.Tag;
import org.openstreetmap.osmosis.core.domain.v0_6.Way;
import org.openstreetmap.osmosis.core.domain.v0_6.WayNode;
import org.openstreetmap.osmosis.core.task.v0_6.Sink;

public class OsmMapParser implements Sink {

    private Set<Long> activeNodeSet;

    private final static Set<String> HIGHWAY_VALUE_SET = Set.of("motorway", "trunk", "primary", "secondary", "tertiary", "residential");
    private final static String HIGHWAY = "highway";

    @Override
    public void initialize(Map<String, Object> arg0) {
        activeNodeSet = new HashSet<>();
    }

    @Override
    public void complete() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'complete'");
    }

    @Override
    public void close() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'close'");
    }

    @Override
    public void process(EntityContainer arg0) {

        Entity entity = arg0.getEntity();

        if (entity instanceof Way) {
            for (Tag tag : entity.getTags()) {
                if (tag.getKey().equals(HIGHWAY) && HIGHWAY_VALUE_SET.contains(tag.getValue())) {
                    for (WayNode node : ((Way) entity).getWayNodes()) {
                        activeNodeSet.add(node.getNodeId());
                    }
                }
            }
        }
    
    }

}
