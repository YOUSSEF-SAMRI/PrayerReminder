package com.tawkit.b.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.tawkit.b.model.ContentItem;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** Lit et écrit contents.json (UTF-8) avec sauvegarde et récupération. */
public class ContentFileStore {

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();
    private static final Type LIST_TYPE = new TypeToken<List<ContentItem>>() { }.getType();

    private final Path file;
    private final Path backup;
    private final Path temp;

    public ContentFileStore(Path file) {
        this.file = Objects.requireNonNull(file, "file obligatoire");
        this.backup = file.resolveSibling(file.getFileName() + ".bak");
        this.temp = file.resolveSibling(file.getFileName() + ".tmp");
    }

    /** Écrit les contenus : sauvegarde de l'ancien fichier, écriture sur un brouillon, puis remplacement. */
    public synchronized void save(List<ContentItem> items) throws IOException {
        Objects.requireNonNull(items, "items obligatoire");
        Files.createDirectories(file.toAbsolutePath().getParent());

        // On ne sauvegarde l'ancien fichier que s'il est valide : on n'écrase jamais une bonne copie avec une mauvaise.
        if (read(file).isPresent()) {
            Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
        }

        Files.writeString(temp, GSON.toJson(items, LIST_TYPE), StandardCharsets.UTF_8);
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /** Lit les contenus. Fichier absent ou corrompu : on revient à la sauvegarde, sinon liste vide. */
    public synchronized List<ContentItem> load() throws IOException {
        Optional<List<ContentItem>> current = read(file);
        if (current.isPresent()) {
            return current.get();
        }
        Optional<List<ContentItem>> saved = read(backup);
        if (saved.isPresent()) {
            Files.copy(backup, file, StandardCopyOption.REPLACE_EXISTING);   // on répare le fichier principal
            return saved.get();
        }
        return new ArrayList<>();
    }

    /** Lit et valide un fichier. Vide si absent, illisible ou invalide. */
    private Optional<List<ContentItem>> read(Path path) {
        if (!Files.isRegularFile(path)) {
            return Optional.empty();
        }
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            List<ContentItem> items = GSON.fromJson(reader, LIST_TYPE);
            return isValid(items) ? Optional.of(items) : Optional.empty();
        } catch (IOException | JsonParseException e) {
            return Optional.empty();
        }
    }

        /** @return la description du premier problème trouvé, ou null si la liste est valide */
    public static String findProblem(List<ContentItem> items) {
        if (items == null) {
            return "Le fichier ne contient pas de liste de contenus.";
        }
        Set<String> ids = new HashSet<>();
        int number = 0;
        for (ContentItem item : items) {
            number++;
            if (item == null) {
                return "Le contenu n°" + number + " est vide.";
            }
            if (item.getId() == null || item.getType() == null
                    || item.getText() == null || item.getContext() == null) {
                return "Le contenu n°" + number
                        + " est incomplet (identifiant, type, texte ou contexte manquant ou inconnu).";
            }
            if (!ids.add(item.getId())) {
                return "Identifiant en double : " + item.getId();
            }
        }
        return null;
    }

    private static boolean isValid(List<ContentItem> items) {
        return findProblem(items) == null;
    }
}