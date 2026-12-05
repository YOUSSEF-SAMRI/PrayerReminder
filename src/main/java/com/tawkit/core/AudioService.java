package com.tawkit.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * Service audio (tâche C8) : joue l'adhan, l'alerte d'iqama et l'alerte avant la prière
 * en réponse aux événements du module A.
 *
 * <p>Clés de configuration (chemins de fichiers audio) :
 * <ul>
 *   <li>{@code c.audio.adhan} : adhan normal, joué à {@code PRAYER_TIME} ;</li>
 *   <li>{@code c.audio.adhanFajr} : version spéciale pour Fajr (sinon l'adhan normal) ;</li>
 *   <li>{@code c.audio.iqama} : alerte jouée à {@code IQAMA} ;</li>
 *   <li>{@code c.audio.before} : alerte jouée à {@code BEFORE_PRAYER}.</li>
 * </ul>
 * Le volume vient de {@code c.volume} (0 à 100), relu à chaque son : un changement dans
 * l'admin s'applique au son suivant.
 *
 * <p><b>Règles :</b> deux sons ne se chevauchent jamais (le précédent est arrêté avant
 * de lancer le suivant) ; un fichier absent ou illisible est signalé au consommateur
 * {@code warnings} mais ne lève jamais d'exception et ne bloque rien.
 */
public class AudioService {

    static final String KEY_ADHAN = "c.audio.adhan";
    static final String KEY_ADHAN_FAJR = "c.audio.adhanFajr";
    static final String KEY_IQAMA = "c.audio.iqama";
    static final String KEY_BEFORE = "c.audio.before";

    private final ConfigService config;
    private final AudioPlayer player;
    private final Consumer<String> warnings;

    /**
     * @param bus      bus d'événements auquel on s'abonne
     * @param config   réglages (chemins des sons, volume)
     * @param player   lecteur de son (vrai ou faux)
     * @param warnings reçoit un message lisible quand un son ne peut pas être joué
     */
    public AudioService(EventBus bus, ConfigService config, AudioPlayer player,
                        Consumer<String> warnings) {
        this.config = config;
        this.player = player;
        this.warnings = warnings;

        bus.subscribe(EventType.PRAYER_TIME, this::onPrayerTime);
        bus.subscribe(EventType.IQAMA, e -> playConfigured(KEY_IQAMA));
        bus.subscribe(EventType.BEFORE_PRAYER, e -> playConfigured(KEY_BEFORE));
    }

    /** Arrête le son en cours (par exemple depuis l'admin). */
    public synchronized void stop() {
        player.stop();
    }

    /** Adhan : version spéciale pour Fajr si elle est configurée, sinon l'adhan normal. */
    private void onPrayerTime(Event event) {
        if ("FAJR".equals(event.prayer())) {
            String fajr = config.get(KEY_ADHAN_FAJR, "");
            if (!fajr.isBlank()) {
                playFile(fajr);
                return;
            }
        }
        playConfigured(KEY_ADHAN);
    }

    /** Joue le fichier configuré pour cette clé ; ne fait rien si aucun son n'est choisi. */
    private void playConfigured(String key) {
        String path = config.get(key, "");
        if (!path.isBlank()) {
            playFile(path);
        }
    }

    private synchronized void playFile(String path) {
        try {
            Path file = Path.of(path);
            if (!Files.isRegularFile(file)) {
                warnings.accept("Fichier audio introuvable : " + path);
                return;
            }
            int volume = Math.max(0, Math.min(100,
                    config.getInt(GeneralTab.KEY_VOLUME, GeneralTab.DEFAULT_VOLUME)));
            player.stop();                  // jamais deux sons en même temps
            player.play(file, volume);
        } catch (IOException | RuntimeException e) {
            warnings.accept("Lecture impossible (" + path + ") : " + e.getMessage());
        }
    }
}