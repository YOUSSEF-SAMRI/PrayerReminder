package com.tawkit.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Applique les réglages saisis dans la fenêtre admin (tâche C5) et les journalise (C4).
 *
 * <p>Cette classe ne contient aucun code graphique : elle est donc testable sans écran.
 * Seules les clés dont la valeur a réellement changé sont écrites et journalisées.
 */
public class AdminSettings {

    /** Préfixe réservé : le hash et le sel du mot de passe ne passent jamais par un onglet. */
    static final String PROTECTED_PREFIX = "c.auth.";

    private final ConfigService config;
    private final AuditLog audit;

    public AdminSettings(ConfigService config, AuditLog audit) {
        this.config = config;
        this.audit = audit;
    }

    /**
     * Écrit les valeurs modifiées, puis sauvegarde la configuration sur disque.
     *
     * @param values clé -> nouvelle valeur
     * @return la liste des clés réellement modifiées (vide si rien n'a changé)
     * @throws IllegalArgumentException si une clé est protégée ({@code c.auth.*})
     */
    public List<String> apply(Map<String, String> values) {
        // On vérifie tout avant d'écrire quoi que ce soit : tout ou rien.
        for (String key : values.keySet()) {
            if (key.startsWith(PROTECTED_PREFIX)) {
                throw new IllegalArgumentException("Clé protégée : " + key);
            }
        }
        List<String> changed = new ArrayList<>();
        for (Map.Entry<String, String> e : values.entrySet()) {
            String oldValue = config.get(e.getKey(), null);
            if (!e.getValue().equals(oldValue)) {
                config.set(e.getKey(), e.getValue());
                audit.log("SET", e.getKey()); // la clé seulement, jamais la valeur
                changed.add(e.getKey());
            }
        }
        if (!changed.isEmpty()) {
            config.save();
        }
        return changed;
    }
}