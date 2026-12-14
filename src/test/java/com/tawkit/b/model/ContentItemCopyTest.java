package com.tawkit.b.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ContentItemCopyTest {

    @Test
    void laCopieGardeLIdentifiantEtLesValeurs() {
        ContentItem original = new ContentItem(ContentType.DHIKR, "نص", "source", ContentContext.MORNING, 33);
        original.setActive(false);

        ContentItem copy = original.copy();

        assertNotSame(original, copy);
        assertEquals(original.getId(), copy.getId());
        assertEquals(ContentType.DHIKR, copy.getType());
        assertEquals("نص", copy.getText());
        assertEquals("source", copy.getSource());
        assertEquals(ContentContext.MORNING, copy.getContext());
        assertEquals(33, copy.getRepetitions());
        assertFalse(copy.isActive());
    }

    @Test
    void modifierLaCopieNeChangePasLOriginal() {
        ContentItem original = new ContentItem(ContentType.AYAH, "avant", null, null, null);
        ContentItem copy = original.copy();

        copy.setText("après");
        copy.setType(ContentType.DUA);

        assertEquals("avant", original.getText());
        assertEquals(ContentType.AYAH, original.getType());
    }

    @Test
    void leTypeNePeutPasEtreNul() {
        ContentItem item = new ContentItem(ContentType.AYAH, "x", null, null, null);

        assertThrows(NullPointerException.class, () -> item.setType(null));
    }
}