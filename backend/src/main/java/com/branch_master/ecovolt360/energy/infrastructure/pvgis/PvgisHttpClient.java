package com.branch_master.ecovolt360.energy.infrastructure.pvgis;

import com.branch_master.ecovolt360.energy.application.exception.PvgisException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.function.LongConsumer;

public class PvgisHttpClient {

    private final PvgisProperties properties;
    private final HttpClient httpClient;
    private final LongConsumer sleeper;

    public PvgisHttpClient(PvgisProperties properties) {
        this(properties, PvgisHttpClient::sleep);
    }

    PvgisHttpClient(PvgisProperties properties, LongConsumer sleeper) {
        this.properties = properties;
        this.httpClient = HttpClient.newBuilder().connectTimeout(properties.connectTimeout()).build();
        this.sleeper = sleeper;
    }

    /** GET com tempo limite. Repete com espera crescente em 429, 5xx (inclui 529) e falha de rede; outros erros falham logo. */
    public String get(URI uri) {
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(properties.readTimeout()).GET().build();
        long waitMillis = properties.initialBackoff().toMillis();
        for (int attempt = 1; ; attempt++) {
            String failure;
            try {
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                int status = response.statusCode();
                if (status == 200) {
                    return response.body();
                }
                if (status != 429 && status < 500) {
                    throw new PvgisException("O PVGIS recusou a requisição (HTTP " + status + "): " + abbreviate(response.body()));
                }
                failure = "HTTP " + status;
            } catch (IOException e) {
                failure = e.getClass().getSimpleName() + ": " + e.getMessage();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new PvgisException("Importação interrompida.", e);
            }
            if (attempt >= properties.maxAttempts()) {
                throw new PvgisException("PVGIS indisponível após " + attempt + " tentativa(s): " + failure);
            }
            sleeper.accept(waitMillis);
            waitMillis *= 2;
        }
    }

    private static String abbreviate(String body) {
        return body.length() <= 200 ? body : body.substring(0, 200) + "...";
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PvgisException("Importação interrompida.", e);
        }
    }
}
