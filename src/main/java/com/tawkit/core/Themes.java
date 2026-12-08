package com.tawkit.core;

import java.awt.Color;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Les thèmes disponibles (tâche C7). Pour en ajouter un, il suffit d'ajouter une ligne
 * dans le bloc {@code static} : la liste de l'onglet « Général » se met à jour toute seule.
 */
public final class Themes {

    /** Thème utilisé si le nom enregistré est inconnu. */
    public static final String DEFAULT = "dark";

    private static final Map<String, Theme> ALL = new LinkedHashMap<>();

    static {
        add(new Theme("light", new Color(0xF5F5F5), new Color(0x222222),
                new Color(0x1B7F5C), new Color(0xBDBDBD)));
        add(new Theme("dark", new Color(0x1E1E1E), new Color(0xEDEDED),
                new Color(0xD4AF37), new Color(0x555555)));
        add(new Theme("green", new Color(0x0B3D2E), new Color(0xF1F8E9),
                new Color(0xFFD54F), new Color(0x2E7D5B)));
    }

    private Themes() {
        // classe utilitaire : on ne l'instancie pas
    }

    private static void add(Theme theme) {
        ALL.put(theme.name(), theme);
    }

    /** @return les noms des thèmes, dans l'ordre de déclaration */
    public static List<String> names() {
        return List.copyOf(ALL.keySet());
    }

    /** @return le thème de ce nom, ou le thème par défaut si le nom est inconnu */
    public static Theme get(String name) {
        return ALL.getOrDefault(name, ALL.get(DEFAULT));
    }
}