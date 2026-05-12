package io.micromcp.scanner.fixture.tools;

import io.micromcp.core.annotation.McpExpose;
import io.micromcp.core.annotation.McpIgnore;

@McpExpose
public class OrderController {

    public void getOrder() {}

    public void createOrder() {}

    @McpIgnore
    public void internalMethod() {}
}
