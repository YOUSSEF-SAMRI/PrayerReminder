package com.tawkit.b.storage;

import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DefaultContentsTest {

    @Test
    void lesContenusParDefautSeChargentEtSontValides() {
        List<ContentItem> items = DefaultContents.load();

        assertFalse(items.isEmpty());
        Set<String> ids = new HashSet<>();
        for (ContentItem item : items) {
            assertNotNull(item.getId());
            assertNotNull(item.getType());
            assertNotNull(item.getText());
            assertNotNull(item.getContext());
            assertTrue(item.isActive(), "actif par défaut : " + item.getId());
            assertTrue(ids.add(item.getId()), "id unique : " + item.getId());
        }
    }

    @Test
    void lArabeDeLaRessourceEstBienLuEnUtf8() {
        String texte = DefaultContents.load().get(0).getText();

        // Si l'encodage était faux, on aurait des "?" ou des caractères bizarres au lieu de lettres arabes.
        assertTrue(texte.chars().anyMatch(c -> c >= 0x0600 && c <= 0x06FF));
    }

    @Disabled("À activer quand les textes validés remplacent les exemples provisoires")
    @Test
    void lesContenusParDefautRespectentLesMinimumsDuCahierDesCharges() {
        List<ContentItem> items = DefaultContents.load();

        assertTrue(compter(items, ContentType.AYAH) >= 20);
        assertTrue(compter(items, ContentType.DUA) >= 10);
        assertTrue(compter(items, ContentType.HADITH) >= 20);
    }

    private static long compter(List<ContentItem> items, ContentType type) {
        return items.stream().filter(i -> i.getType() == type).count();
    }
}