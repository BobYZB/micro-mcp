package io.micromcp.adapter.rest;

import io.micromcp.adapter.*;
import io.micromcp.scanner.*;

import java.util.*;

public class AnnotationDiscoveryStrategy implements DiscoveryStrategy {
    @Override
    public String getName() {
        return "annotation";
    }

    @Override
    public List<RestEndpointDescriptor> discover(DiscoveryContext context) {
        List<RestEndpointDescriptor> endpoints = new ArrayList<>();
        ClassScanner scanner = new ClassScanner();
        ScanResult result = scanner.scan(context.getConfig().getScanPackages(), true);

        for (Class<?> clazz : result.getToolClasses()) {
            RestEndpointDescriptor desc = new RestEndpointDescriptor();
            desc.setOperationId(clazz.getSimpleName());
            desc.setDescription("REST endpoint for " + clazz.getName());
            desc.setMethod("POST");
            desc.setPath("/" + clazz.getSimpleName());
            endpoints.add(desc);
        }
        return endpoints;
    }
}
