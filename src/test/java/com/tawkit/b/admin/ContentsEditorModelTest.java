package com.tawkit.b.admin;

import com.tawkit.b.model.ContentContext;
import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.tawkit.b.model.ContentType.*;
import static org.junit.jupiter.api.Assertions.*;

class ContentsEditorModelTest {

    private ContentItem original1;
    private ContentItem original2;
    private ContentItem original3;
    private ContentsEditorModel model;

    @BeforeEach
    void preparer() {
        original1 = item("1", AYAH);
        original2 = item("2", DUA);
        original3 = item("3", AYAH);
        model = new ContentsEditorModel();
        model.load(List.of(original1, original2, original3));
    }

    private static ContentItem item(String text, ContentType type) {
        return new ContentItem(type, text, null, ContentContext.ANY, null);
    }

    private List<String> texts(ContentType filter) {
        List<String> result = new ArrayList<>();
        for (ContentItem item : model.visible(filter)) {
            result.add(item.getText());
        }
        return result;
    }

    @Test
    void laListeEstFiltrableParType() {
        assertEquals(List.of("1", "2", "3"), texts(null));
        assertEquals(List.of("1", "3"), texts(AYAH));
        assertEquals(List.of("2"), texts(DUA));
        assertEquals(List.of(), texts(HADITH));
    }

    @Test
    void leBrouillonEstUneCopieEtNeModifiePasLaSource() {
        ContentItem premier = model.visible(null).get(0);

        model.update(premier, AYAH, "changé", null, ContentContext.ANY, null, true);

        assertEquals("1", original1.getText());
    }

    @Test
    void ajouterNettoieLeTexteEtMetLeContenuALaFin() {
        ContentItem ajoute = model.add(HADITH, "  nouveau  ", "   ", null, 3);

        assertEquals("nouveau", ajoute.getText());
        assertNull(ajoute.getSource());
        assertEquals(ContentContext.ANY, ajoute.getContext());
        assertTrue(ajoute.isActive());
        assertEquals("nouveau", texts(null).get(3));
    }

    @Test
    void ajouterRefuseUnTexteVideOuDesRepetitionsInvalides() {
        assertThrows(IllegalArgumentException.class, () -> model.add(AYAH, "   ", null, null, null));
        assertThrows(IllegalArgumentException.class, () -> model.add(AYAH, null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> model.add(AYAH, "x", null, null, 0));
        assertEquals(3, model.visible(null).size());
    }

    @Test
    void modifierChangeLeTypeLeContexteEtLActivation() {
        ContentItem deux = model.visible(DUA).get(0);

        model.update(deux, AYAH, "deux", "source", ContentContext.MORNING, 5, false);

        assertEquals(List.of("1", "deux", "3"), texts(AYAH));
        assertEquals(List.of(), texts(DUA));
        ContentItem enregistre = model.snapshot().get(1);
        assertFalse(enregistre.isActive());
        assertEquals(ContentContext.MORNING, enregistre.getContext());
        assertEquals(5, enregistre.getRepetitions());
    }

    @Test
    void supprimerRetireLeContenu() {
        model.remove(model.visible(DUA).get(0));

        assertEquals(List.of("1", "3"), texts(null));
    }

    @Test
    void descendreUnContenuFiltreEchangeAvecLeSuivantDuMemeType() {
        ContentItem un = model.visible(AYAH).get(0);

        assertTrue(model.moveDown(un, AYAH));

        assertEquals(List.of("3", "2", "1"), texts(null));
        assertFalse(model.moveDown(un, AYAH));        // déjà en bas parmi les ayat
    }

    @Test
    void monterLePremierContenuEstImpossible() {
        assertFalse(model.moveUp(model.visible(null).get(0), null));
    }

    @Test
    void monterEchangeAvecLePrecedent() {
        ContentItem trois = model.visible(null).get(2);

        assertTrue(model.moveUp(trois, null));

        assertEquals(List.of("1", "3", "2"), texts(null));
    }

    @Test
    void unContenuInconnuEstRefuse() {
        assertThrows(IllegalArgumentException.class, () -> model.remove(item("inconnu", AYAH)));
        assertThrows(IllegalArgumentException.class, () -> model.moveUp(item("inconnu", AYAH), null));
    }

    @Test
    void lInstantaneEstIndependantDuBrouillon() {
        List<ContentItem> instantane = model.snapshot();

        instantane.get(0).setText("modifié");

        assertEquals("1", texts(null).get(0));
    }

    @Test
    void lesRepetitionsSontLuesProprement() {
        assertNull(ContentsEditorModel.parseRepetitions(""));
        assertNull(ContentsEditorModel.parseRepetitions(null));
        assertEquals(33, ContentsEditorModel.parseRepetitions(" 33 "));
        assertThrows(IllegalArgumentException.class, () -> ContentsEditorModel.parseRepetitions("abc"));
        assertThrows(IllegalArgumentException.class, () -> ContentsEditorModel.parseRepetitions("0"));
        assertThrows(IllegalArgumentException.class, () -> ContentsEditorModel.parseRepetitions("-4"));
    }
}