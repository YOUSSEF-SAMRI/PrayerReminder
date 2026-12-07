package com.tawkit.core;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;

/**
 * Vrai client Internet d'Open-Meteo (tâche C9) : prévisions sur 7 jours, gratuites et
 * sans clé d'accès. Les délais sont courts : une connexion lente ne doit pas bloquer
 * l'application, seulement retarder la mise à jour.
 */
public class OpenMeteoClient implements WeatherClient {

    static final String URL = "https://api.open-meteo.com/v1/forecast"
            + "?latitude=%s&longitude=%s"
            + "&daily=weather_code,temperature_2m_max,temperature_2m_min"
            + "&forecast_days=7&timezone=auto";

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    /** @return l'adresse de la requête (Locale.ROOT : un point décimal, jamais une virgule) */
    static String urlFor(double latitude, double longitude) {
        return String.format(Locale.ROOT, URL,
                String.format(Locale.ROOT, "%.4f", latitude),
                String.format(Locale.ROOT, "%.4f", longitude));
    }

    @Override
    public String fetch(double latitude, double longitude) throws IOException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(urlFor(latitude, longitude)))
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
        try {
            HttpResponse<String> response =
                    http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                throw new IOException("Open-Meteo a répondu " + response.statusCode());
            }
            return response.body();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("requête interrompue", e);
        }
    }
}