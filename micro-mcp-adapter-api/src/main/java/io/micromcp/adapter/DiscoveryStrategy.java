package io.micromcp.adapter;

import java.util.List;

public interface DiscoveryStrategy {
    String getName();
    List<RestEndpointDescriptor> discover(DiscoveryContext context);
}
