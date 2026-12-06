package com.tawkit.core;

import java.time.LocalDate;

/**
 * Prévision d'une journée (tâche C9).
 *
 * @param date jour concerné
 * @param code code météo WMO d'Open-Meteo (0 = ciel dégagé, 61 = pluie...)
 * @param max  température maximale, en °C
 * @param min  température minimale, en °C
 */
public record WeatherDay(LocalDate date, int code, double max, double min) {
}