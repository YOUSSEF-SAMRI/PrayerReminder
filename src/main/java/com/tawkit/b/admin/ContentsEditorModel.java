package com.tawkit.b.admin;

import com.tawkit.b.model.ContentContext;
import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Brouillon de la liste des contenus pour l'éditeur admin : rien n'est appliqué avant « Enregistrer ». */
public final class ContentsEditorModel {

    private final List<ContentItem> items = new ArrayList<>();

    /** Remplace le brouillon par une copie des contenus donnés. */
    public void load(List<ContentItem> source) {
        items.clear();
        for (ContentItem item : source) {
            items.add(item.copy());
        }
    }

    /** Contenus du brouillon, dans l'ordre. filter == null : tous les types. */
    public List<ContentItem> visible(ContentType filter) {
        List<ContentItem> result = new ArrayList<>();
        for (ContentItem item : items) {
            if (filter == null || item.getType() == filter) {
                result.add(item);
            }
        }
        return result;
    }

    public ContentItem add(ContentType type, String text, String source,
                           ContentContext context, Integer repetitions) {
        check(type, text, repetitions);
        ContentItem item = new ContentItem(type, text.trim(), blankToNull(source), context, repetitions);
        items.add(item);
        return item;
    }

    public void update(ContentItem item, ContentType type, String text, String source,
                       ContentContext context, Integer repetitions, boolean active) {
        requireKnown(item);
        check(type, text, repetitions);
        item.setType(type);
        item.setText(text.trim());
        item.setSource(blankToNull(source));
        item.setContext(context == null ? ContentContext.ANY : context);
        item.setRepetitions(repetitions);
        item.setActive(active);
    }

    public void remove(ContentItem item) {
        requireKnown(item);
        items.remove(item);
    }

    /** Monte d'un cran parmi les contenus visibles. @return false si déjà en haut */
    public boolean moveUp(ContentItem item, ContentType filter) {
        return move(item, filter, -1);
    }

    /** Descend d'un cran parmi les contenus visibles. @return false si déjà en bas */
    public boolean moveDown(ContentItem item, ContentType filter) {
        return move(item, filter, +1);
    }

    /** Copie du brouillon, prête à être enregistrée. */
    public List<ContentItem> snapshot() {
        List<ContentItem> copies = new ArrayList<>();
        for (ContentItem item : items) {
            copies.add(item.copy());
        }
        return copies;
    }

    /** Lit le champ « répétitions » : vide = aucune répétition. */
    public static Integer parseRepetitions(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        int value;
        try {
            value = Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Les répétitions doivent être un nombre entier.");
        }
        if (value < 1) {
            throw new IllegalArgumentException("Les répétitions doivent valoir au moins 1.");
        }
        return value;
    }

    private boolean move(ContentItem item, ContentType filter, int step) {
        requireKnown(item);
        List<ContentItem> visible = visible(filter);
        int index = visible.indexOf(item);
        int neighborIndex = index + step;
        if (index < 0 || neighborIndex < 0 || neighborIndex >= visible.size()) {
            return false;
        }
        Collections.swap(items, items.indexOf(item), items.indexOf(visible.get(neighborIndex)));
        return true;
    }

    private void requireKnown(ContentItem item) {
        if (item == null || !items.contains(item)) {
            throw new IllegalArgumentException("Contenu inconnu.");
        }
    }

    private static void check(ContentType type, String text, Integer repetitions) {
        if (type == null) {
            throw new IllegalArgumentException("Le type est obligatoire.");
        }
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Le texte est obligatoire.");
        }
        if (repetitions != null && repetitions < 1) {
            throw new IllegalArgumentException("Les répétitions doivent valoir au moins 1.");
        }
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}