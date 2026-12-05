package com.tawkit.core;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Lecteur de son (tâche C8). Interface : {@link AudioService} ne sait pas comment le son
 * est joué, ce qui permet de le tester avec un faux lecteur.
 */
public interface AudioPlayer {

    /**
     * Démarre la lecture d'un fichier et rend la main tout de suite (non bloquant).
     *
     * <p>Important : cette méthode est appelée depuis le thread de l'EventBus. Si elle
     * attendait la fin du son, elle bloquerait tous les autres événements.
     *
     * @param file          fichier audio existant
     * @param volumePercent volume de 0 à 100
     * @throws IOException si le fichier ne peut pas être lu ou son format n'est pas géré
     */
    void play(Path file, int volumePercent) throws IOException;

    /** Arrête le son en cours, s'il y en a un. Sans effet sinon. */
    void stop();
}