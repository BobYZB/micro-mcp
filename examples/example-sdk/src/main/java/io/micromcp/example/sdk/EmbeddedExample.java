package io.micromcp.example.sdk;

import io.micromcp.sdk.MicroMcp;

/**
 * 嵌入式 SDK 示例：在 Java main() 中启动 micro-mcp
 */
public class EmbeddedExample {
    public static void main(String[] args) throws Exception {
        MicroMcp mcp = MicroMcp.builder()
                .port(9090)
                .transport("sse")
                .build();

        mcp.startAsync();
        System.out.println("micro-mcp started on port 9090, isRunning=" + mcp.isRunning());
        System.out.println("Press Ctrl+C to stop");

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            mcp.stop();
            System.out.println("micro-mcp stopped");
        }));

        Thread.currentThread().join();
    }
}
