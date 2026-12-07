package com.tawkit.core;

import java.util.List;

/**
 * Prévision météo affichée (tâche C9).
 *
 * @param days      les jours, du plus ancien au plus récent (vide si aucune donnée)
 * @param fromCache vrai si ces données viennent du cache local et non d'une mise à jour récente
 */
public record Forecast(List<WeatherDay> days, boolean fromCache) {

    /** Aucune donnée : ni Internet, ni cache. L'écran n'affiche alors simplement rien. */
    public static final Forecast EMPTY = new Forecast(List.of(), false);
}