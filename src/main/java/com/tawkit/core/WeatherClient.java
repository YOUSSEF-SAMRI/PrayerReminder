package com.tawkit.core;

import java.io.IOException;

/**
 * Va chercher la prévision météo (tâche C9). Interface : le service ne sait pas d'où
 * viennent les données, ce qui permet de le tester sans Internet.
 */
public interface WeatherClient {

    /**
     * @param latitude  latitude du lieu, en degrés
     * @param longitude longitude du lieu, en degrés
     * @return le texte JSON brut de la réponse
     * @throws IOException si le serveur est injoignable ou répond une erreur
     */
    String fetch(double latitude, double longitude) throws IOException;
}