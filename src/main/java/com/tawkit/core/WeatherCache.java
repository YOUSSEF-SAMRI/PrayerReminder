package com.tawkit.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;

/**
 * Cache local de la dernière réponse météo valide (tâche C9), pour l'affichage sans Internet.
 *
 * <p>L'écriture passe par un fichier temporaire puis un renommage : une coupure de courant
 * pendant l'écriture ne peut pas laisser un cache à moitié écrit.
 */
public class WeatherCache {

    private final Path file;
    private final Path tmp;

    public WeatherCache(Path file) {
        this.file = file;
        this.tmp = file.resolveSibling(file.getFileName() + ".tmp");
    }

    /** Remplace le cache par cette réponse. */
    public void save(String json) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        Files.writeString(tmp, json, StandardCharsets.UTF_8);
        try {
            Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** @return le contenu du cache, ou vide s'il n'existe pas ou n'est pas lisible */
    public Optional<String> load() {
        try {
            return Files.isRegularFile(file)
                    ? Optional.of(Files.readString(file, StandardCharsets.UTF_8))
                    : Optional.empty();
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        }
    }
}