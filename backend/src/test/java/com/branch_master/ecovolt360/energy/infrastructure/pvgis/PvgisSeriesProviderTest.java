package com.branch_master.ecovolt360.energy.infrastructure.pvgis;

import com.branch_master.ecovolt360.energy.application.dto.PvgisHourDTO;
import com.branch_master.ecovolt360.energy.application.exception.PvgisException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

import static com.branch_master.ecovolt360.energy.EnergyFixtures.solarSystem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PvgisSeriesProviderTest {

    private HttpServer server;
    private PvgisSeriesProvider provider;
    private volatile String responseBody;
    private volatile String requestedQuery;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/seriescalc", exchange -> {
            requestedQuery = exchange.getRequestURI().getRawQuery();
            byte[] body = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        PvgisProperties properties = new PvgisProperties("http://127.0.0.1:" + server.getAddress().getPort() + "/seriescalc",
                2023, List.of(2026, 2027), 1, Duration.ofMillis(10), Duration.ofSeconds(2), Duration.ofSeconds(5));
        provider = new PvgisSeriesProvider(new PvgisHttpClient(properties), properties, new ObjectMapper());
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void shouldCallSeriescalcWithTheProjectParametersAndReturnTheHourlySeries() throws IOException {
        try (var sample = getClass().getResourceAsStream("/pvgis/seriescalc-sample.json")) {
            responseBody = new String(sample.readAllBytes(), StandardCharsets.UTF_8);
        }

        List<PvgisHourDTO> hourly = provider.fetchHourlySeries(solarSystem(new BigDecimal("5.00")));

        assertEquals(48, hourly.size());
        assertEquals("20230101:0010", hourly.get(0).time());
        assertEquals("20230101:1510", hourly.get(15).time());
        assertEquals(0, new BigDecimal("3600.8").compareTo(hourly.get(15).power()));
        assertEquals("lat=-27.60&lon=-48.55&peakpower=5.00&loss=14.0&angle=27.0&aspect=180.0&pvcalculation=1"
                + "&raddatabase=PVGIS-ERA5&startyear=2023&endyear=2023&outputformat=json", requestedQuery);
    }

    @Test
    void shouldFailWithClearMessageWhenTheResponseHasNoHourlySeries() {
        responseBody = "{\"outputs\":{}}";

        PvgisException error = assertThrows(PvgisException.class,
                () -> provider.fetchHourlySeries(solarSystem(new BigDecimal("5.00"))));

        assertTrue(error.getMessage().contains("sem série horária válida"));
    }

    @Test
    void shouldFailWithClearMessageWhenTheResponseIsNotJson() {
        responseBody = "<html>manutenção</html>";

        PvgisException error = assertThrows(PvgisException.class,
                () -> provider.fetchHourlySeries(solarSystem(new BigDecimal("5.00"))));

        assertTrue(error.getMessage().contains("formato inesperado"));
    }
}
