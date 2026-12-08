package com.tawkit.b.storage;

import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ContentRepositoryTest {

    private ContentRepository repo;

    @BeforeEach
    void preparer() {
        repo = new ContentRepository();
    }

    private ContentItem item(ContentType type) {
        return new ContentItem(type, "نص", null, null, null);
    }

    @Test
    void ajouterPuisToutRetrouver() {
        ContentItem a = item(ContentType.AYAH);
        repo.add(a);

        assertEquals(1, repo.findAll().size());
        assertTrue(repo.findById(a.getId()).isPresent());
    }

    @Test
    void ajouterDeuxFoisLeMemeContenuEstRefuse() {
        ContentItem a = item(ContentType.AYAH);
        repo.add(a);

        assertThrows(IllegalArgumentException.class, () -> repo.add(a));
    }

    @Test
    void supprimerParId() {
        ContentItem a = item(ContentType.DUA);
        repo.add(a);

        assertTrue(repo.removeById(a.getId()));
        assertFalse(repo.removeById(a.getId()));   // déjà supprimé
        assertTrue(repo.findAll().isEmpty());
    }

    @Test
    void findActiveByTypeIgnoreLesInactifsEtLesAutresTypes() {
        ContentItem ayahActif = item(ContentType.AYAH);
        ContentItem ayahInactif = item(ContentType.AYAH);
        ayahInactif.setActive(false);
        ContentItem dua = item(ContentType.DUA);
        repo.add(ayahActif);
        repo.add(ayahInactif);
        repo.add(dua);

        List<ContentItem> resultat = repo.findActiveByType(ContentType.AYAH);

        assertEquals(1, resultat.size());
        assertSame(ayahActif, resultat.get(0));
    }

    @Test
    void laListeRendueParFindAllNEstPasModifiable() {
        repo.add(item(ContentType.HADITH));

        assertThrows(UnsupportedOperationException.class,
                () -> repo.findAll().clear());
    }
        @Test
    void replaceAllRemplaceToutLeContenu() {
        repo.add(item(ContentType.AYAH));
        ContentItem nouveau = item(ContentType.DUA);

        repo.replaceAll(List.of(nouveau));

        assertEquals(1, repo.findAll().size());
        assertSame(nouveau, repo.findAll().get(0));
    }
}