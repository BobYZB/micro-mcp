package io.micromcp.adapter;

import io.micromcp.core.Lifecycle;
import io.micromcp.core.ToolDefinition;
import io.micromcp.config.AdapterConfig;

import java.util.List;

public interface ProtocolAdapter extends Lifecycle {
    String getProtocol();
    List<ToolDefinition> discoverTools(AdapterConfig config);
}
