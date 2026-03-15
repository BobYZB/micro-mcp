package io.micromcp.protocol.handler;

import io.micromcp.protocol.JsonRpcException;
import io.micromcp.protocol.MethodHandler;

import java.util.HashMap;
import java.util.Map;

public class InitializeHandler implements MethodHandler {

    private final String serverName;
    private final String serverVersion;

    public InitializeHandler(String serverName, String serverVersion) {
        this.serverName = serverName;
        this.serverVersion = serverVersion;
    }

    @Override
    public Object handle(Map<String, Object> params) throws JsonRpcException {
        Map<String, Object> result = new HashMap<String, Object>();
        result.put("protocolVersion", "2024-11-05");

        Map<String, Object> serverInfo = new HashMap<String, Object>();
        serverInfo.put("name", serverName);
        serverInfo.put("version", serverVersion);
        result.put("serverInfo", serverInfo);

        Map<String, Object> capabilities = new HashMap<String, Object>();
        capabilities.put("tools", new HashMap<String, Object>());
        capabilities.put("resources", new HashMap<String, Object>());
        capabilities.put("prompts", new HashMap<String, Object>());
        result.put("capabilities", capabilities);

        return result;
    }
}
