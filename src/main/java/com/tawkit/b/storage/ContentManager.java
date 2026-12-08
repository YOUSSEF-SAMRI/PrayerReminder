package com.tawkit.b.storage;

import com.tawkit.b.model.ContentItem;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

/** Relie le disque (ContentFileStore) et la mémoire (ContentRepository). */
public class ContentManager {

    private final ContentFileStore store;
    private final ContentRepository repository = new ContentRepository();

    public ContentManager(ContentFileStore store) {
        this.store = Objects.requireNonNull(store, "store obligatoire");
    }

    public ContentRepository getRepository() {
        return repository;
    }

    /** Charge le fichier ; s'il est absent ou irrécupérable, on part des contenus par défaut. */
    public synchronized void start() throws IOException {
        List<ContentItem> items = store.load();
        if (items.isEmpty()) {
            items = DefaultContents.load();
            store.save(items);
        }
        repository.replaceAll(items);
    }

    /** Enregistre l'état actuel de la mémoire sur le disque. */
    public synchronized void saveChanges() throws IOException {
        store.save(repository.findAll());
    }
}