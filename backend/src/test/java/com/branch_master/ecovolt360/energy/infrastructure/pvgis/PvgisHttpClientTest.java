package com.branch_master.ecovolt360.energy.infrastructure.pvgis;

import com.branch_master.ecovolt360.energy.application.exception.PvgisException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PvgisHttpClientTest {

    private static final String BODY = "{\"ok\":true}";

    private HttpServer server;
    private URI uri;
    private final Queue<Integer> statuses = new ConcurrentLinkedQueue<>();
    private final AtomicInteger requests = new AtomicInteger();
    private final List<Long> sleeps = new ArrayList<>();
    private volatile long delayMillis;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/seriescalc", exchange -> {
            requests.incrementAndGet();
            try {
                Thread.sleep(delayMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            int status = statuses.size() > 1 ? statuses.poll() : statuses.peek();
            byte[] body = (status == 200 ? BODY : "erro " + status).getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        uri = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/seriescalc");
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private PvgisHttpClient client(int maxAttempts, Duration readTimeout) {
        PvgisProperties properties = new PvgisProperties("unused", 2023, List.of(2026), maxAttempts,
                Duration.ofMillis(100), Duration.ofSeconds(2), readTimeout);
        return new PvgisHttpClient(properties, sleeps::add);
    }

    @Test
    void shouldReturnTheBodyWhenTheFirstAttemptSucceeds() {
        statuses.add(200);

        assertEquals(BODY, client(3, Duration.ofSeconds(2)).get(uri));
        assertEquals(1, requests.get());
        assertTrue(sleeps.isEmpty());
    }

    @Test
    void shouldRetryAfterRateLimitAndThenSucceed() {
        statuses.addAll(List.of(429, 200));

        assertEquals(BODY, client(3, Duration.ofSeconds(2)).get(uri));
        assertEquals(2, requests.get());
        assertEquals(List.of(100L), sleeps);
    }

    @Test
    void shouldWaitLongerBetweenAttemptsWhenServiceIsOverloaded() {
        statuses.addAll(List.of(529, 529, 200));

        assertEquals(BODY, client(4, Duration.ofSeconds(2)).get(uri));
        assertEquals(3, requests.get());
        assertEquals(List.of(100L, 200L), sleeps);
    }

    @Test
    void shouldFailWithClearMessageAfterAllAttempts() {
        statuses.add(503);

        PvgisException error = assertThrows(PvgisException.class, () -> client(3, Duration.ofSeconds(2)).get(uri));

        assertTrue(error.getMessage().contains("PVGIS indisponível após 3 tentativa(s)"));
        assertTrue(error.getMessage().contains("HTTP 503"));
        assertEquals(3, requests.get());
        assertEquals(2, sleeps.size());
    }

    @Test
    void shouldNotRetryWhenPvgisRejectsTheRequest() {
        statuses.add(400);

        PvgisException error = assertThrows(PvgisException.class, () -> client(3, Duration.ofSeconds(2)).get(uri));

        assertTrue(error.getMessage().contains("HTTP 400"));
        assertEquals(1, requests.get());
        assertTrue(sleeps.isEmpty());
    }

    @Test
    void shouldRetryAndFailWhenTheServiceIsUnreachable() throws IOException {
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            closedPort = socket.getLocalPort();
        }

        PvgisException error = assertThrows(PvgisException.class,
                () -> client(2, Duration.ofSeconds(2)).get(URI.create("http://127.0.0.1:" + closedPort + "/seriescalc")));

        assertTrue(error.getMessage().contains("PVGIS indisponível após 2 tentativa(s)"));
        assertEquals(1, sleeps.size());
    }

    @Test
    void shouldGiveUpWhenTheResponseTakesLongerThanTheTimeout() {
        statuses.add(200);
        delayMillis = 600;

        PvgisException error = assertThrows(PvgisException.class, () -> client(2, Duration.ofMillis(150)).get(uri));

        assertTrue(error.getMessage().contains("PVGIS indisponível após 2 tentativa(s)"));
        assertEquals(1, sleeps.size());
    }
}
