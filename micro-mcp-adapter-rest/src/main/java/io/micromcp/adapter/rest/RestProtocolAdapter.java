package io.micromcp.adapter.rest;

import io.micromcp.adapter.*;
import io.micromcp.config.AdapterConfig;
import io.micromcp.core.*;

import java.util.*;

public class RestProtocolAdapter implements ProtocolAdapter {
    private final AdapterConfig config;
    private final RestEndpointScanner scanner;
    private final RestToolInvoker invoker;
    private final Map<String, RestEndpointDescriptor> endpointMap = new HashMap<>();

    public RestProtocolAdapter(AdapterConfig config) {
        this.config = config;
        this.scanner = new RestEndpointScanner();
        SimpleHttpClient httpClient = new SimpleHttpClient(
            config.getBaseUrl(),
            config.getConnectTimeout(),
            config.getReadTimeout()
        );
        this.invoker = new RestToolInvoker(httpClient);
    }

    @Override
    public String getProtocol() {
        return "rest";
    }

    @Override
    public List<ToolDefinition> discoverTools(AdapterConfig config) {
        DiscoveryContext context = new DiscoveryContext();
        context.setConfig(config);
        context.setClassLoader(Thread.currentThread().getContextClassLoader());

        List<RestEndpointDescriptor> endpoints = scanner.scan(context);
        List<ToolDefinition> tools = new ArrayList<>();

        for (RestEndpointDescriptor endpoint : endpoints) {
            ToolDefinition tool = convertToToolDefinition(endpoint);
            tools.add(tool);
            endpointMap.put(tool.getName(), endpoint);
        }
        return tools;
    }

    @Override
    public void start() {
    }

    @Override
    public void stop() {
    }

    @Override
    public boolean isRunning() {
        return true;
    }

    private ToolDefinition convertToToolDefinition(RestEndpointDescriptor endpoint) {
        ToolDefinition tool = new ToolDefinition();
        tool.setName(endpoint.getOperationId());
        tool.setDescription(endpoint.getDescription());

        JsonSchema inputSchema = new JsonSchema();
        inputSchema.setType("object");
        tool.setInputSchema(inputSchema);
        return tool;
    }

    public ToolResult invokeTool(String toolName, Map<String, Object> arguments) {
        RestEndpointDescriptor endpoint = endpointMap.get(toolName);
        if (endpoint == null) {
            ToolResult result = new ToolResult();
            ContentItem item = new ContentItem();
            item.setType("text");
            item.setText("Tool not found: " + toolName);
            List<ContentItem> content = new ArrayList<>();
            content.add(item);
            result.setContent(content);
            result.setError(true);
            return result;
        }
        return invoker.invoke(endpoint, arguments);
    }
}
