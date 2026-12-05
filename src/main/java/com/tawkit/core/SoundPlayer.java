package com.tawkit.core;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Vrai lecteur audio (tâche C8), basé sur {@code javax.sound.sampled}.
 *
 * <p>Formats gérés pour l'instant : WAV (et AIFF, AU). Le MP3 sera ajouté avec JLayer.
 * La lecture est non bloquante : {@link #play} rend la main tout de suite, le son se joue
 * dans un thread géré par Java.
 *
 * <p>Limite connue : un {@link Clip} charge tout le fichier en mémoire. Un adhan WAV de
 * quelques minutes pèse quelques dizaines de Mo, ce qui reste acceptable.
 */
public class SoundPlayer implements AudioPlayer {

    /** Gain minimal utilisé quand le volume est à 0 (en décibels), si la ligne n'en donne pas. */
    static final float SILENCE_DB = -80f;

    /** Son en cours de lecture, ou {@code null}. */
    private Clip current;

    @Override
    public synchronized void play(Path file, int volumePercent) throws IOException {
        stop();
        try (AudioInputStream in = AudioSystem.getAudioInputStream(file.toFile())) {
            Clip clip = AudioSystem.getClip();
            clip.open(in);                           // charge le son en mémoire
            applyVolume(clip, volumePercent);
            // Quand le son se termine (ou est arrêté), on libère la ligne audio.
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    clip.close();
                }
            });
            current = clip;
            clip.start();                            // non bloquant
        } catch (UnsupportedAudioFileException e) {
            throw new IOException("Format audio non géré (WAV seulement) : " + file.getFileName(), e);
        } catch (LineUnavailableException | IllegalArgumentException e) {
            throw new IOException("Aucune sortie audio disponible : " + e.getMessage(), e);
        }
    }

    @Override
    public synchronized void stop() {
        if (current != null) {
            current.stop();                          // déclenche le listener, qui ferme la ligne
            current = null;
        }
    }

    /** Règle le volume du clip, si la ligne audio permet de le régler. */
    private static void applyVolume(Clip clip, int volumePercent) {
        if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            gain.setValue(gainDb(volumePercent, gain.getMinimum()));
        }
    }

    /**
     * Convertit un volume en pourcentage en gain en décibels.
     *
     * <p>L'oreille entend de façon logarithmique : 50 % de volume ne se règle pas à la
     * moitié du gain, mais à environ -6 dB. 100 % donne 0 dB (le son d'origine).
     *
     * @param volumePercent volume de 0 à 100 (borné si hors de cet intervalle)
     * @param minDb         gain minimal permis par la ligne audio
     */
    static float gainDb(int volumePercent, float minDb) {
        int v = Math.max(0, Math.min(100, volumePercent));
        if (v == 0) {
            return minDb;
        }
        float db = (float) (20.0 * Math.log10(v / 100.0));
        return Math.max(minDb, db);
    }
}