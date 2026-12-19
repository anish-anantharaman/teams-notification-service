package com.anish.teams.support;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.awaitility.Awaitility.await;

/** Minimal in-process HTTP server standing in for the Teams webhook. */
public class FakeWebhookServer implements AutoCloseable {

    private final HttpServer server;
    private final List<String> bodies = new CopyOnWriteArrayList<>();
    private final List<String> contentTypes = new CopyOnWriteArrayList<>();
    private volatile int status = 200;

    public FakeWebhookServer() {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        server.createContext("/webhook", exchange -> {
            contentTypes.add(String.valueOf(exchange.getRequestHeaders().getFirst("Content-Type")));
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] resp = (status == 200 ? "1" : "error").getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, resp.length);
            exchange.getResponseBody().write(resp);
            exchange.close();
            bodies.add(body);
        });
        server.start();
    }

    public FakeWebhookServer respondWith(int status) {
        this.status = status;
        return this;
    }

    public String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/webhook";
    }

    public String awaitBody(int count) {
        await().atMost(Duration.ofSeconds(5)).until(() -> bodies.size() >= count);
        return bodies.get(count - 1);
    }

    public List<String> contentTypes() {
        return contentTypes;
    }

    public int received() {
        return bodies.size();
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
