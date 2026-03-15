package io.micromcp.adapter.rest;

import io.micromcp.adapter.*;

import java.util.*;

public class RestEndpointScanner {
    private final List<DiscoveryStrategy> strategies = new ArrayList<>();

    public RestEndpointScanner() {
        strategies.add(new AnnotationDiscoveryStrategy());
    }

    public List<RestEndpointDescriptor> scan(DiscoveryContext context) {
        List<RestEndpointDescriptor> allEndpoints = new ArrayList<>();
        for (DiscoveryStrategy strategy : strategies) {
            allEndpoints.addAll(strategy.discover(context));
        }
        return allEndpoints;
    }
}
