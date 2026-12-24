package com.tawkit.core;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Durée d'un fichier audio (WAV ou MP3), mémorisée tant que le fichier ne change pas. */
public final class AudioDuration {

    private static final Map<String, Integer> CACHE = new ConcurrentHashMap<>();

    private AudioDuration() { }

    /** @return la durée en secondes, ou 0 si elle est inconnue (pas de fichier, illisible) */
    public static int seconds(String path) {
        if (path == null || path.isBlank()) {
            return 0;
        }
        File file = new File(path.trim());
        if (!file.isFile()) {
            return 0;
        }
        String key = file.getAbsolutePath() + "|" + file.lastModified() + "|" + file.length();
        return CACHE.computeIfAbsent(key, k -> read(file));
    }

    private static int read(File file) {
        try {
            AudioFileFormat format = AudioSystem.getAudioFileFormat(file);
            Object micros = format.properties().get("duration");     // fourni par mp3spi
            if (micros instanceof Long value && value > 0) {
                return (int) Math.ceil(value / 1_000_000.0);
            }
            float rate = format.getFormat().getFrameRate();
            if (format.getFrameLength() > 0 && rate > 0) {
                return (int) Math.ceil(format.getFrameLength() / rate);
            }
        } catch (UnsupportedAudioFileException | IOException | RuntimeException e) {
            System.err.println("Audio : durée illisible pour " + file.getName());
        }
        return 0;
    }
}