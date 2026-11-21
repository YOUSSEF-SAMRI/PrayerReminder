package com.tawkit.b.storage;

import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Garde les contenus en mémoire. (Lecture et écriture du JSON : étape 5.) */
public class ContentRepository {

    private final List<ContentItem> items = new ArrayList<>();

    /** Ajoute un contenu. Refuse un identifiant déjà présent. */
    public void add(ContentItem item) {
        Objects.requireNonNull(item, "item obligatoire");
        if (findById(item.getId()).isPresent()) {
            throw new IllegalArgumentException("Identifiant déjà présent : " + item.getId());
        }
        items.add(item);
    }

    /** Supprime le contenu portant cet id. Renvoie true si quelque chose a été supprimé. */
    public boolean removeById(String id) {
        return items.removeIf(item -> item.getId().equals(id));
    }

    /** Cherche un contenu par son identifiant. */
    public Optional<ContentItem> findById(String id) {
        for (ContentItem item : items) {
            if (item.getId().equals(id)) {
                return Optional.of(item);
            }
        }
        return Optional.empty();
    }

    /** Renvoie une COPIE non modifiable de tous les contenus, dans l'ordre. */
    public List<ContentItem> findAll() {
        return List.copyOf(items);
    }

    /** Contenus actifs d'un type donné (par exemple tous les ayat actifs). */
    public List<ContentItem> findActiveByType(ContentType type) {
        List<ContentItem> result = new ArrayList<>();
        for (ContentItem item : items) {
            if (item.isActive() && item.getType() == type) {
                result.add(item);
            }
        }
        return result;
    }
        /** Remplace tout le contenu (utilisé après lecture du fichier). */
    public void replaceAll(List<ContentItem> newItems) {
        Objects.requireNonNull(newItems, "newItems obligatoire");
        items.clear();
        items.addAll(newItems);
    }
}