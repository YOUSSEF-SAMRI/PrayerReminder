package com.tawkit.b.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.tawkit.b.model.ContentItem;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Objects;

/** Export et import de contents.json depuis l'onglet admin. Un import invalide ne modifie rien. */
public final class ContentsTransfer {

    /** Taille maximale d'un fichier à importer (5 Mo). */
    public static final long MAX_IMPORT_BYTES = 5L * 1024 * 1024;

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();
    private static final Type LIST_TYPE = new TypeToken<List<ContentItem>>() { }.getType();

    /** Résultat d'une lecture : soit les contenus, soit un message d'erreur lisible par l'admin. */
    public record ImportResult(List<ContentItem> items, String error) {
        public boolean isOk() {
            return error == null;
        }
    }

    private ContentsTransfer() {
        // classe utilitaire
    }

    /** Écrit les contenus dans un fichier UTF-8 (écriture sur un brouillon, puis remplacement). */
    public static void export(Path target, List<ContentItem> items) throws IOException {
        Objects.requireNonNull(target, "target obligatoire");
        Objects.requireNonNull(items, "items obligatoire");
        String problem = ContentFileStore.findProblem(items);
        if (problem != null) {
            throw new IllegalArgumentException("Export impossible : " + problem);
        }
        Files.createDirectories(target.toAbsolutePath().getParent());
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        Files.writeString(temp, GSON.toJson(items, LIST_TYPE), StandardCharsets.UTF_8);
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /** Lit et vérifie un fichier de contenus. Ne lance jamais d'exception et ne modifie rien. */
    public static ImportResult read(Path source) {
        try {
            if (source == null || !Files.isRegularFile(source)) {
                return failure("Le fichier est introuvable.");
            }
            if (Files.size(source) > MAX_IMPORT_BYTES) {
                return failure("Le fichier est trop gros (5 Mo au maximum).");
            }
            String json = Files.readString(source, StandardCharsets.UTF_8);   // refuse tout octet non UTF-8
            List<ContentItem> items = GSON.fromJson(json, LIST_TYPE);
            String problem = ContentFileStore.findProblem(items);
            if (problem != null) {
                return failure(problem);
            }
            if (items.isEmpty()) {
                return failure("Le fichier ne contient aucun contenu.");
            }
            return new ImportResult(items, null);
        } catch (JsonParseException e) {
            return failure("Le fichier n'est pas un fichier de contenus valide (JSON incorrect).");
        } catch (CharacterCodingException e) {
            return failure("Le fichier n'est pas encodé en UTF-8.");
        } catch (IOException e) {
            return failure("Le fichier est illisible : " + e.getMessage());
        }
    }

    private static ImportResult failure(String message) {
        return new ImportResult(null, message);
    }
}