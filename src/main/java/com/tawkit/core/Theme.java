package com.tawkit.core;

import java.awt.Color;

/**
 * Un thème visuel (tâche C7) : un nom et les couleurs de base de l'écran.
 *
 * <p>C'est un {@code record} : une simple boîte de valeurs, sans comportement.
 *
 * @param name       nom stocké dans la config ({@code c.theme})
 * @param background couleur de fond des panneaux
 * @param foreground couleur du texte
 * @param accent     couleur d'accentuation (pour les modules qui veulent mettre un élément en valeur,
 *                   par exemple la prochaine prière)
 * @param border     couleur des bordures de zones
 */
public record Theme(String name, Color background, Color foreground, Color accent, Color border) {
}