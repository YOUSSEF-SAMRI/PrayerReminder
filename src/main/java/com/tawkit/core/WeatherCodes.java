package com.tawkit.core;

/**
 * Transforme un code météo WMO d'Open-Meteo (0, 61, 95...) en clé de texte traduit (tâche C9).
 *
 * <p>Un code inconnu donne {@code weather.unknown} : l'écran affiche un tiret, jamais d'erreur.
 */
final class WeatherCodes {

    private WeatherCodes() {
        // classe utilitaire : on ne l'instancie pas
    }

    /** @return la clé du texte dans {@code i18n/messages_*.properties} */
    static String key(int code) {
        if (code == 0 || code == 1) return "weather.clear";
        if (code == 2) return "weather.partly";
        if (code == 3) return "weather.cloudy";
        if (code == 45 || code == 48) return "weather.fog";
        if (code >= 51 && code <= 57) return "weather.drizzle";
        if (code >= 61 && code <= 67) return "weather.rain";
        if (code >= 80 && code <= 82) return "weather.showers";
        if ((code >= 71 && code <= 77) || code == 85 || code == 86) return "weather.snow";
        if (code >= 95 && code <= 99) return "weather.storm";
        return "weather.unknown";
    }
}