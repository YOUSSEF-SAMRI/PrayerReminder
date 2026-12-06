package com.tawkit.core;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * Fond d'écran image (tâche C7) : vérification et lecture du fichier.
 *
 * <p>Règle du cahier des charges : jpg ou png, moins de 1 Mo. {@link #load} ne lève
 * jamais d'exception : une image absente, trop lourde ou illisible donne simplement
 * {@code null}, et l'écran garde la couleur du thème.
 *
 * <p>Limite connue : on mémorise le chemin d'origine, pas une copie. Si le fichier est
 * supprimé ou déplacé, l'écran retombe sur la couleur du thème.
 */
public final class BackgroundImage {

    /** Clé de config : chemin de l'image de fond ; vide = pas d'image. */
    public static final String KEY_IMAGE = "c.background.image";

    /** Taille maximale : 1 Mo. */
    public static final long MAX_BYTES = 1_048_576L;

    static final List<String> EXTENSIONS = List.of(".jpg", ".jpeg", ".png");

    private BackgroundImage() {
        // classe utilitaire : on ne l'instancie pas
    }

    /**
     * Vérifie un chemin d'image non vide.
     *
     * @return un message d'erreur, ou {@code null} si l'image est utilisable
     */
    public static String check(String path) {
        Path file;
        try {
            file = Path.of(path);
        } catch (InvalidPathException e) {
            return "chemin invalide.";
        }
        if (!Files.isRegularFile(file)) {
            return "fichier introuvable.";
        }
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (EXTENSIONS.stream().noneMatch(name::endsWith)) {
            return "format non géré (jpg ou png seulement).";
        }
        try {
            long size = Files.size(file);
            if (size > MAX_BYTES) {
                return "image trop lourde (" + size / 1024 + " Ko, maximum "
                        + MAX_BYTES / 1024 + " Ko).";
            }
            if (ImageIO.read(file.toFile()) == null) {
                return "image illisible.";
            }
        } catch (IOException | RuntimeException e) {
            return "image illisible.";
        }
        return null;
    }

    /** @return l'image, ou {@code null} si le chemin est vide ou l'image inutilisable */
    public static BufferedImage load(String path) {
        if (path == null || path.isBlank() || check(path.trim()) != null) {
            return null;
        }
        try {
            return ImageIO.read(Path.of(path.trim()).toFile());
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }
}