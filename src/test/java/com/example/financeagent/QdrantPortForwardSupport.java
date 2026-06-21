package com.example.financeagent;

import org.springframework.test.context.DynamicPropertyRegistry;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Duration;
import java.lang.ProcessBuilder.Redirect;

final class QdrantPortForwardSupport {

    private static final String NAMESPACE = "finance-agent";
    private static final String POD_SELECTOR = "app=qdrant";
    private static final int FORWARDED_HTTP_PORT = 16333;
    private static final int FORWARDED_GRPC_PORT = 16334;
    private static final Duration STARTUP_TIMEOUT = Duration.ofSeconds(20);

    private static Process portForwardProcess;

    private QdrantPortForwardSupport() {
    }

    static synchronized void ensureStarted() {
        if (isPortOpen(FORWARDED_HTTP_PORT) && isPortOpen(FORWARDED_GRPC_PORT)) {
            return;
        }
        if (portForwardProcess != null && portForwardProcess.isAlive()) {
            waitForPorts();
            return;
        }

        try {
            String podName = resolveQdrantPodName();
            portForwardProcess = new ProcessBuilder(
                    "kubectl",
                    "port-forward",
                    "-n",
                    NAMESPACE,
                    "pod/" + podName,
                    FORWARDED_HTTP_PORT + ":6333",
                    FORWARDED_GRPC_PORT + ":6334"
            ).redirectOutput(Redirect.DISCARD)
                    .redirectError(Redirect.DISCARD)
                    .start();
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to start kubectl port-forward for Qdrant", exception);
        }

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (portForwardProcess != null && portForwardProcess.isAlive()) {
                portForwardProcess.destroy();
            }
        }));

        waitForPorts();
    }

    static void register(DynamicPropertyRegistry registry) {
        registry.add("finance-agent.qdrant-url", () -> "http://127.0.0.1:" + FORWARDED_HTTP_PORT);
        registry.add("finance-agent.qdrant-grpc-port", () -> FORWARDED_GRPC_PORT);
    }

    private static void waitForPorts() {
        long deadline = System.nanoTime() + STARTUP_TIMEOUT.toNanos();
        while (System.nanoTime() < deadline) {
            if (isPortOpen(FORWARDED_HTTP_PORT) && isPortOpen(FORWARDED_GRPC_PORT)) {
                return;
            }
            try {
                Thread.sleep(500L);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while waiting for Qdrant port-forward", exception);
            }
        }
        throw new IllegalStateException("Timed out waiting for Qdrant port-forward on 16333/16334");
    }

    private static String resolveQdrantPodName() throws IOException {
        Process process = new ProcessBuilder(
                "kubectl",
                "get",
                "pod",
                "-n",
                NAMESPACE,
                "-l",
                POD_SELECTOR,
                "-o",
                "jsonpath={.items[0].metadata.name}"
        ).redirectOutput(Redirect.PIPE)
                .redirectError(Redirect.PIPE)
                .start();

        try {
            int exitCode = process.waitFor();
            String output = new String(process.getInputStream().readAllBytes()).trim();
            if (exitCode != 0 || output.isEmpty()) {
                throw new IllegalStateException("Failed to resolve Qdrant pod name: " + output);
            }
            return output;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while resolving Qdrant pod name", exception);
        }
    }

    private static boolean isPortOpen(int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 500);
            return true;
        } catch (IOException exception) {
            return false;
        }
    }
}
