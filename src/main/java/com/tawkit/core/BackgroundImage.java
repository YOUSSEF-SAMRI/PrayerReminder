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
 * <p>Les messages d'erreur de {@link #check} sont traduits par {@link I18n} (C10).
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

    /** Un défaut trouvé : la clé du texte à afficher et ses valeurs. */
    private record Problem(String key, Object[] args) {
    }

    private BackgroundImage() {
        // classe utilitaire : on ne l'instancie pas
    }

    /**
     * Vérifie un chemin d'image non vide.
     *
     * @return un message d'erreur dans la langue active, ou {@code null} si l'image est utilisable
     */
    public static String check(String path, I18n i18n) {
        Problem problem = find(path);
        return problem == null ? null : i18n.t(problem.key(), problem.args());
    }

    /** @return l'image, ou {@code null} si le chemin est vide ou l'image inutilisable */
    public static BufferedImage load(String path) {
        if (path == null || path.isBlank() || find(path.trim()) != null) {
            return null;
        }
        try {
            return ImageIO.read(Path.of(path.trim()).toFile());
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /** Les contrôles, du moins cher au plus cher ; {@code null} si tout est bon. */
    private static Problem find(String path) {
        Path file;
        try {
            file = Path.of(path);
        } catch (InvalidPathException e) {
            return new Problem("image.invalidPath", new Object[0]);
        }
        if (!Files.isRegularFile(file)) {
            return new Problem("image.notFound", new Object[0]);
        }
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (EXTENSIONS.stream().noneMatch(name::endsWith)) {
            return new Problem("image.format", new Object[0]);
        }
        try {
            long size = Files.size(file);
            if (size > MAX_BYTES) {
                return new Problem("image.tooBig", new Object[]{size / 1024, MAX_BYTES / 1024});
            }
            if (ImageIO.read(file.toFile()) == null) {
                return new Problem("image.unreadable", new Object[0]);
            }
        } catch (IOException | RuntimeException e) {
            return new Problem("image.unreadable", new Object[0]);
        }
        return null;
    }
}