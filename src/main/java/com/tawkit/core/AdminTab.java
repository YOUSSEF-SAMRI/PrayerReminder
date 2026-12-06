package com.tawkit.core;

import javax.swing.JComponent;
import java.util.Map;

/**
 * Onglet de la fenêtre admin (tâche C5). Chaque module (A, B, C) fournit le sien.
 *
 * <p>Cycle de vie : {@link #load} remplit l'écran avec la config actuelle ; si
 * l'admin clique sur « Enregistrer », la fenêtre appelle {@link #validate} puis
 * {@link #getValues} ; s'il clique sur « Annuler », rien n'est appelé et la
 * config reste intacte.
 *
 * <p>Règle du cahier des charges : un module n'écrit que ses propres clés
 * (préfixes {@code a.}, {@code b.}, {@code c.}).
 */
public interface AdminTab {

    /** Titre affiché sur l'onglet. */
    String getTitle();

    /** Le contenu de l'onglet (créé une seule fois). */
    JComponent getComponent();

    /** Remplit les champs avec les valeurs actuelles de la configuration. */
    void load(ConfigService config);

    /** Les valeurs saisies : clé de config -> nouvelle valeur (texte). */
    Map<String, String> getValues();

    /** @return un message d'erreur à afficher, ou {@code null} si tout est valide */
    default String validate() {
        return null;
    }
}