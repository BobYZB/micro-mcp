package io.micromcp.protocol;

import java.util.Map;

@FunctionalInterface
public interface MethodHandler {
    Object handle(Map<String, Object> params) throws JsonRpcException;
}
