package io.micromcp.protocol.handler;

import io.micromcp.protocol.JsonRpcException;
import io.micromcp.protocol.MethodHandler;

import java.util.HashMap;
import java.util.Map;

public class PingHandler implements MethodHandler {

    @Override
    public Object handle(Map<String, Object> params) throws JsonRpcException {
        return new HashMap<String, Object>();
    }
}
