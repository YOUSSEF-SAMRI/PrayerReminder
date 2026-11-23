package com.tawkit.core;

import java.util.function.Consumer;

public interface EventBus {

    /** Diffuse l'événement à tous les abonnés de son type. */
    void publish(Event event);

    /**
     * S'abonne à un type d'événement.
     * ATTENTION : le gestionnaire s'exécute HORS du thread Swing.
     * Tout affichage doit passer par SwingUtilities.invokeLater(...).
     */
    void subscribe(EventType type, Consumer<Event> handler);
}