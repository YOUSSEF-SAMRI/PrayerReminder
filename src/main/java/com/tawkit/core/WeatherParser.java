package com.tawkit.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Lit la réponse JSON d'Open-Meteo (tâche C9).
 *
 * <p>On attend {@code {"daily": {"time": [...], "weather_code": [...],
 * "temperature_2m_max": [...], "temperature_2m_min": [...]}}}. Toute réponse qui ne
 * ressemble pas à ça est refusée avec une {@link IllegalArgumentException} : on ne
 * garde (et on n'affiche) jamais une réponse à moitié lisible.
 */
public final class WeatherParser {

    private WeatherParser() {
        // classe utilitaire : on ne l'instancie pas
    }

    /**
     * @param json texte de la réponse
     * @return les jours de la prévision (au moins un)
     * @throws IllegalArgumentException si le texte n'est pas une prévision valide
     */
    public static List<WeatherDay> parse(String json) {
        try {
            JsonObject daily = JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("daily");
            JsonArray time = daily.getAsJsonArray("time");
            JsonArray codes = daily.getAsJsonArray("weather_code");
            JsonArray max = daily.getAsJsonArray("temperature_2m_max");
            JsonArray min = daily.getAsJsonArray("temperature_2m_min");

            int n = time.size();
            if (n == 0 || codes.size() != n || max.size() != n || min.size() != n) {
                throw new IllegalArgumentException("prévision vide ou incohérente");
            }
            List<WeatherDay> days = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                days.add(new WeatherDay(
                        LocalDate.parse(time.get(i).getAsString()),
                        codes.get(i).getAsInt(),
                        max.get(i).getAsDouble(),
                        min.get(i).getAsDouble()));
            }
            return List.copyOf(days);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (RuntimeException e) {
            // JSON mal formé, champ absent ou nul, date illisible : tout revient à « réponse invalide »
            throw new IllegalArgumentException("réponse météo invalide : " + e.getClass().getSimpleName(), e);
        }
    }
}