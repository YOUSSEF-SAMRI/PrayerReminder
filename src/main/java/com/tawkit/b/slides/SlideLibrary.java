package com.tawkit.b.slides;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

/** Dossier des slides (images jpg ou png de moins de 1 Mo) : liste, import avec vérifications, suppression. */
public final class SlideLibrary {

    /** Taille maximale d'une image : 1 Mo. */
    public static final long MAX_BYTES = 1024L * 1024L;
    /** Largeur et hauteur maximales, pour ne pas saturer la mémoire à l'ouverture. */
    public static final int MAX_SIDE = 4000;

    private static final Set<String> EXTENSIONS = Set.of("jpg", "jpeg", "png");

    /** Résultat d'un import : message à montrer à l'admin, et fichier créé si l'import a réussi. */
    public record ImportResult(boolean ok, String message, Path stored) { }

    private final Path directory;

    public SlideLibrary(Path directory) {
        this.directory = Objects.requireNonNull(directory, "directory obligatoire");
    }

    public Path getDirectory() {
        return directory;
    }

    /** Images du dossier (jpg, jpeg, png), triées par nom. Dossier absent : liste vide. */
    public List<Path> list() {
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(directory)) {
            return files.filter(Files::isRegularFile)
                    .filter(file -> hasAllowedExtension(file.getFileName().toString()))
                    .sorted(Comparator.comparing(file -> file.getFileName().toString().toLowerCase(Locale.ROOT)))
                    .toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    /** Copie l'image dans le dossier des slides, si elle respecte les règles. Sinon, rien n'est copié. */
    public ImportResult importFile(Path source) {
        if (source == null || !Files.isRegularFile(source)) {
            return refused("Le fichier est introuvable.");
        }
        String name = source.getFileName().toString();
        if (!hasAllowedExtension(name)) {
            return refused("Seuls les fichiers jpg et png sont acceptés.");
        }
        String problem = SlideImages.problem(source);
        if (problem != null) {
            return refused(problem);
        }
        try {
            Files.createDirectories(directory);
            Path target = uniqueTarget(safeName(name));
            Files.copy(source, target);
            return new ImportResult(true, "Slide ajoutée : " + target.getFileName(), target);
        } catch (IOException e) {
            return refused("La copie a échoué : " + e.getMessage());
        }
    }

    /** Supprime une slide du dossier. Seuls les fichiers de la liste peuvent être supprimés. */
    public boolean delete(String fileName) {
        for (Path file : list()) {
            if (file.getFileName().toString().equals(fileName)) {
                try {
                    return Files.deleteIfExists(file);
                } catch (IOException e) {
                    return false;
                }
            }
        }
        return false;
    }

    private Path uniqueTarget(String name) {
        int dot = name.lastIndexOf('.');
        String base = name.substring(0, dot);
        String extension = name.substring(dot);
        Path target = directory.resolve(name);
        for (int n = 2; Files.exists(target); n++) {
            target = directory.resolve(base + "-" + n + extension);
        }
        return target;
    }

    /** Garde les lettres, chiffres, point, tiret et souligné ; le reste devient « _ ». */
    private static String safeName(String original) {
        String name = original.replaceAll("[^\\p{L}\\p{N}._-]", "_");
        int dot = name.lastIndexOf('.');
        String base = name.substring(0, dot);
        String extension = name.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (base.isBlank() || base.chars().allMatch(c -> c == '.')) {
            base = "slide";
        }
        if (base.length() > 80) {
            base = base.substring(0, 80);
        }
        return base + "." + extension;
    }

    private static boolean hasAllowedExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot >= 0 && EXTENSIONS.contains(fileName.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    private static ImportResult refused(String message) {
        return new ImportResult(false, message, null);
    }
}