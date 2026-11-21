package com.tawkit.b.rotation;

import com.tawkit.b.model.ContentContext;
import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;
import com.tawkit.b.storage.ContentRepository;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Choisit le contenu suivant, sans jamais répéter le même deux fois de suite. */
public class ContentRotator {

    private final ContentRepository repository;
    // Pour chaque type, l'identifiant du dernier contenu proposé.
    private final Map<ContentType, String> lastShownId = new EnumMap<>(ContentType.class);

    public ContentRotator(ContentRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository obligatoire");
    }

    /**
     * Renvoie le contenu suivant du type et du contexte demandés.
     * Vide s'il n'y en a aucun. Avec un seul candidat, il est renvoyé à chaque fois.
     */
    public synchronized Optional<ContentItem> next(ContentType type, ContentContext context) {
        List<ContentItem> candidates = eligible(type, context);
        if (candidates.isEmpty()) {
            return Optional.empty();
        }

        int nextIndex = 0;
        String lastId = lastShownId.get(type);
        if (lastId != null) {
            for (int i = 0; i < candidates.size(); i++) {
                if (candidates.get(i).getId().equals(lastId)) {
                    nextIndex = (i + 1) % candidates.size();
                    break;
                }
            }
        }

        ContentItem chosen = candidates.get(nextIndex);
        lastShownId.put(type, chosen.getId());
        return Optional.of(chosen);
    }

    /** Contenus actifs du bon type et du bon contexte, dans l'ordre de la liste. */
    private List<ContentItem> eligible(ContentType type, ContentContext context) {
        List<ContentItem> result = new ArrayList<>();
        for (ContentItem item : repository.findActiveByType(type)) {
            if (item.getContext() == context) {
                result.add(item);
            }
        }
        return result;
    }
}