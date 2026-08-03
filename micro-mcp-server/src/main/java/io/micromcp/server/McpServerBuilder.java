package io.micromcp.server;

import io.micromcp.adapter.AdapterConfig;
import io.micromcp.adapter.AdapterRegistry;
import io.micromcp.adapter.ProtocolAdapter;
import io.micromcp.adapter.rest.RestProtocolAdapter;
import io.micromcp.core.DefaultMcpRegistry;
import io.micromcp.core.McpRegistry;
import io.micromcp.core.PromptDefinition;
import io.micromcp.core.ResourceDefinition;
import io.micromcp.core.ToolDefinition;
import io.micromcp.core.ProtocolEra;
import io.micromcp.core.ProtocolVersion;
import io.micromcp.protocol.EraRoutingProtocolHandler;
import io.micromcp.protocol.JsonRpcCodec;
import io.micromcp.protocol.JsonRpcRequest;
import io.micromcp.protocol.JsonRpcResponse;
import io.micromcp.protocol.McpProtocolHandler;
import io.micromcp.protocol.ModernProtocolHandler;
import io.micromcp.protocol.ProtocolHandler;
import io.micromcp.scanner.ClassScanner;
import io.micromcp.scanner.ScanResult;
import io.micromcp.security.RequestHandler;
import io.micromcp.security.SecurityFilterChain;
import io.micromcp.security.SecurityModule;
import io.micromcp.transport.McpTransport;
import io.micromcp.transport.MessageContext;
import io.micromcp.transport.SecurityConfig;
import io.micromcp.transport.TransportConfig;
import io.micromcp.transport.TransportRegistry;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Fluent builder for {@link McpServer}.
 */
public class McpServerBuilder {

    private McpTransport transport;
    private McpRegistry registry;
    private String serverName = "micro-mcp";
    private String serverVersion = "1.0.0";
    private AdapterConfig restAdapterConfig;
    private ClassScanner classScanner = new ClassScanner();
    private final List<String> scanPackages = new ArrayList<String>();
    private final List<String> openApiSpecs = new ArrayList<String>();
    private SecurityFilterChain securityFilterChain;
    private SecurityConfig securityConfig;
    private String protocolVersion = ProtocolVersion.DEFAULT_MODERN.getValue();

    McpServerBuilder() {
    }

    public McpServerBuilder transport(McpTransport transport) {
        this.transport = transport;
        return this;
    }

    /**
     * Select a transport by type using the SPI registry.
     *
     * @param type   the transport type identifier (e.g. "sse", "stdio", "streamable-http")
     * @param config transport configuration; the type field is overwritten with {@code type}
     */
    public McpServerBuilder transport(String type, TransportConfig config) {
        if (type == null || type.trim().isEmpty()) {
            throw new IllegalArgumentException("transport type cannot be null or empty");
        }
        if (config == null) {
            throw new IllegalArgumentException("TransportConfig cannot be null");
        }
        TransportConfig effective = new TransportConfig();
        effective.setType(type);
        effective.setHost(config.getHost());
        effective.setPort(config.getPort());
        effective.setBasePath(config.getBasePath());
        effective.setSecurity(config.getSecurity());
        this.transport = TransportRegistry.create(effective);
        return this;
    }

    public McpServerBuilder registry(McpRegistry registry) {
        this.registry = registry;
        return this;
    }

    public McpServerBuilder serverName(String serverName) {
        this.serverName = serverName;
        return this;
    }

    public McpServerBuilder serverVersion(String serverVersion) {
        this.serverVersion = serverVersion;
        return this;
    }

    /**
     * Set the default/advertised MCP protocol version. This version is used for
     * modern {@code server/discover} responses and as the fallback when a client
     * does not declare a protocol version.
     */
    public McpServerBuilder protocolVersion(String protocolVersion) {
        if (protocolVersion == null || protocolVersion.isEmpty()) {
            throw new IllegalArgumentException("protocolVersion cannot be null or empty");
        }
        this.protocolVersion = protocolVersion;
        return this;
    }

    public McpServerBuilder restAdapter(AdapterConfig config) {
        this.restAdapterConfig = config;
        return this;
    }

    public McpServerBuilder scanner(ClassScanner classScanner) {
        if (classScanner == null) {
            throw new IllegalArgumentException("classScanner cannot be null");
        }
        this.classScanner = classScanner;
        return this;
    }

    public McpServerBuilder scanPackage(String basePackage) {
        if (basePackage == null || basePackage.isEmpty()) {
            throw new IllegalArgumentException("basePackage cannot be null or empty");
        }
        this.scanPackages.add(basePackage);
        return this;
    }

    public McpServerBuilder scanPackages(List<String> basePackages) {
        if (basePackages == null) {
            throw new IllegalArgumentException("basePackages cannot be null");
        }
        for (String basePackage : basePackages) {
            scanPackage(basePackage);
        }
        return this;
    }

    public McpServerBuilder openApiSpec(String specJson) {
        if (specJson == null || specJson.trim().isEmpty()) {
            throw new IllegalArgumentException("specJson cannot be null or empty");
        }
        this.openApiSpecs.add(specJson);
        return this;
    }

    public McpServerBuilder securityFilterChain(SecurityFilterChain securityFilterChain) {
        this.securityFilterChain = securityFilterChain;
        return this;
    }

    /**
     * Configure method-level security (authentication, authorization, rate limiting)
     * from a transport-level {@link SecurityConfig}. A {@link SecurityFilterChain}
     * is assembled automatically during {@link #build()}.
     */
    public McpServerBuilder securityConfig(SecurityConfig securityConfig) {
        this.securityConfig = securityConfig;
        return this;
    }

    /**
     * Build and return the configured {@link McpServer}.
     *
     * @throws IllegalStateException if no transport has been set
     */
    public McpServer build() {
        if (transport == null) {
            throw new IllegalStateException("McpServer requires a transport — call transport(...) before build()");
        }

        McpRegistry effectiveRegistry = registry != null ? registry : new DefaultMcpRegistry();
        List<ProtocolAdapter> adapters = new ArrayList<ProtocolAdapter>();
        registerDiscoveredTools(effectiveRegistry, adapters);

        final McpProtocolHandler legacyHandler = new McpProtocolHandler(
                effectiveRegistry, serverName, serverVersion);
        final ModernProtocolHandler modernHandler = new ModernProtocolHandler(
                effectiveRegistry, serverName, serverVersion, protocolVersion);
        final ProtocolHandler protocolHandler = new EraRoutingProtocolHandler(
                legacyHandler, modernHandler);
        final ProtocolEraDetector eraDetector = new ProtocolEraDetector(protocolVersion);

        JsonRpcCodec codec = new JsonRpcCodec();

        SecurityFilterChain effectiveChain = securityFilterChain;
        if (effectiveChain == null && securityConfig != null && securityConfig.isEnabled()) {
            effectiveChain = SecurityModule.fromConfig(securityConfig, new RequestHandler() {
                private final ProtocolEra defaultEra = defaultEraFor(protocolVersion);

                @Override
                public JsonRpcResponse handle(JsonRpcRequest request) {
                    return protocolHandler.handleRequest("default", defaultEra, request);
                }

                @Override
                public JsonRpcResponse handle(MessageContext context, JsonRpcRequest request) {
                    String sessionId = context.getSessionId();
                    if (sessionId == null) {
                        sessionId = "default";
                    }
                    return protocolHandler.handleRequest(sessionId,
                            eraDetector.detect(context, request), request);
                }

                private ProtocolEra defaultEraFor(String version) {
                    ProtocolVersion parsed = ProtocolVersion.parse(version);
                    return parsed != null ? parsed.getEra() : ProtocolEra.LEGACY;
                }
            });
        }

        return new McpServer(transport, effectiveRegistry, protocolHandler, codec, adapters, effectiveChain, eraDetector);
    }

    private void registerDiscoveredTools(McpRegistry registry, List<ProtocolAdapter> adapters) {
        List<String> packages = effectiveScanPackages();
        if (packages.isEmpty() && openApiSpecs.isEmpty()) {
            return;
        }

        if (restAdapterConfig == null) {
            throw new IllegalStateException("Package scanning requires restAdapter(...) configuration");
        }

        ProtocolAdapter adapter = AdapterRegistry.create("rest", restAdapterConfig);
        adapters.add(adapter);

        RestProtocolAdapter restAdapter = null;
        if (adapter instanceof RestProtocolAdapter) {
            restAdapter = (RestProtocolAdapter) adapter;
        } else if (!openApiSpecs.isEmpty()) {
            throw new IllegalStateException(
                    "OpenAPI specs require a REST adapter, but got: " + adapter.getProtocol());
        }

        for (String basePackage : packages) {
            try {
                ScanResult result = classScanner.scan(basePackage);
                List<ToolDefinition> tools = adapter.discoverTools(result.getToolClasses());
                for (ToolDefinition tool : tools) {
                    registerTool(registry, tool, "package scan " + basePackage);
                }
                List<ResourceDefinition> resources = adapter.discoverResources(result.getResourceClasses());
                for (ResourceDefinition resource : resources) {
                    registerResource(registry, resource, "package scan " + basePackage);
                }
                List<PromptDefinition> prompts = adapter.discoverPrompts(result.getPromptClasses());
                for (PromptDefinition prompt : prompts) {
                    registerPrompt(registry, prompt, "package scan " + basePackage);
                }
            } catch (Exception e) {
                throw new IllegalStateException("Failed to scan package: " + basePackage, e);
            }
        }

        for (String specJson : openApiSpecs) {
            List<ToolDefinition> tools = restAdapter.discoverOpenApiTools(specJson);
            for (ToolDefinition tool : tools) {
                registerTool(registry, tool, "OpenAPI spec");
            }
        }
    }

    private void registerTool(McpRegistry registry, ToolDefinition tool, String source) {
        if (registry.getTool(tool.getName()) != null) {
            throw new IllegalStateException("Duplicate tool name '" + tool.getName()
                    + "' discovered from " + source);
        }
        registry.registerTool(tool);
    }

    private void registerResource(McpRegistry registry, ResourceDefinition resource, String source) {
        if (registry.getResource(resource.getUri()) != null) {
            throw new IllegalStateException("Duplicate resource URI '" + resource.getUri()
                    + "' discovered from " + source);
        }
        registry.registerResource(resource);
    }

    private void registerPrompt(McpRegistry registry, PromptDefinition prompt, String source) {
        if (registry.getPrompt(prompt.getName()) != null) {
            throw new IllegalStateException("Duplicate prompt name '" + prompt.getName()
                    + "' discovered from " + source);
        }
        registry.registerPrompt(prompt);
    }

    private List<String> effectiveScanPackages() {
        Set<String> packages = new LinkedHashSet<String>();
        packages.addAll(scanPackages);
        if (restAdapterConfig != null && restAdapterConfig.getScanPackages() != null) {
            packages.addAll(restAdapterConfig.getScanPackages());
        }
        return new ArrayList<String>(packages);
    }
}
