package com.tawkit.core;

import javax.swing.SwingUtilities;
import java.util.function.Consumer;

/**
 * Mode plein écran sans bordures pour la TV (tâche C7), réglable depuis l'admin.
 *
 * <p>Clé : {@code c.fullscreen} ({@code true} ou {@code false}, faux par défaut). Dès que
 * l'admin enregistre un autre choix, la fenêtre est prévenue sans redémarrage.
 *
 * <p>Ce service ne connaît pas la fenêtre : il envoie le choix à un {@code Consumer}
 * (dans {@code Main}, {@code window::setFullscreen}). On peut donc le tester sans écran.
 */
public class FullscreenService {

    /** Clé de config : plein écran sans bordures. */
    public static final String KEY_FULLSCREEN = "c.fullscreen";

    private final ConfigService config;
    private final Consumer<Boolean> sink;

    /**
     * @param config réglages ({@code c.fullscreen})
     * @param sink   reçoit {@code true} (plein écran) ou {@code false} (fenêtre normale)
     */
    public FullscreenService(ConfigService config, Consumer<Boolean> sink) {
        this.config = config;
        this.sink = sink;
        // La notification peut arriver depuis n'importe quel thread : on repasse par Swing.
        config.addListener(KEY_FULLSCREEN, (key, value) -> SwingUtilities.invokeLater(this::apply));
    }

    /** @return vrai si le plein écran est demandé ; toute valeur illisible donne faux */
    public boolean isFullscreen() {
        return Boolean.parseBoolean(config.get(KEY_FULLSCREEN, "false").trim());
    }

    /** Envoie le choix actuel à la fenêtre. À appeler depuis le thread Swing. */
    public void apply() {
        sink.accept(isFullscreen());
    }
}