package com.tawkit.b.storage;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.tawkit.b.model.ContentItem;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Contenus livrés avec l'application (ressource du jar). */
public final class DefaultContents {

    private static final String RESOURCE = "/b/default-contents.json";
    private static final Gson GSON = new Gson();
    private static final Type LIST_TYPE = new TypeToken<List<ContentItem>>() { }.getType();

    private DefaultContents() {
        // classe utilitaire : on ne crée jamais d'objet
    }

    /** Lit les contenus par défaut depuis le jar. */
    public static List<ContentItem> load() {
        try (InputStream in = DefaultContents.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Ressource manquante : " + RESOURCE);
            }
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                List<ContentItem> items = GSON.fromJson(reader, LIST_TYPE);
                return (items == null) ? new ArrayList<>() : items;
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}