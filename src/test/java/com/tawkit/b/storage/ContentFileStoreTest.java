package com.tawkit.b.storage;

import com.tawkit.b.model.ContentContext;
import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ContentFileStoreTest {

    @TempDir
    Path dossier;

    private Path fichier;
    private Path sauvegarde;
    private ContentFileStore store;

    @BeforeEach
    void preparer() {
        fichier = dossier.resolve("contents.json");
        sauvegarde = dossier.resolve("contents.json.bak");
        store = new ContentFileStore(fichier);
    }

    private static List<ContentItem> liste(String texte) {
        return List.of(new ContentItem(ContentType.AYAH, texte, null, ContentContext.ANY, null));
    }

    @Test
    void ecrirePuisRelireDonneLesMemesContenus() throws IOException {
        ContentItem avecTout = new ContentItem(ContentType.DHIKR, "سبحان الله", "Source",
                ContentContext.AFTER_PRAYER, 33);
        ContentItem minimal = new ContentItem(ContentType.DUA, "دعاء", null, null, null);
        store.save(List.of(avecTout, minimal));

        List<ContentItem> relus = store.load();

        assertEquals(2, relus.size());
        assertEquals(avecTout.getId(), relus.get(0).getId());
        assertEquals("سبحان الله", relus.get(0).getText());
        assertEquals(33, relus.get(0).getRepetitions());
        assertNull(relus.get(1).getSource());
        assertEquals(ContentContext.ANY, relus.get(1).getContext());
    }

    @Test
    void lArabeEstEcritEnUtf8SansEtreTransformeEnCodes() throws IOException {
        store.save(liste("بسم"));

        String brut = Files.readString(fichier, StandardCharsets.UTF_8);

        assertTrue(brut.contains("بسم"));
        assertFalse(brut.contains("\\u"));
    }

    @Test
    void sansFichierLeResultatEstUneListeVide() throws IOException {
        assertTrue(store.load().isEmpty());
    }

    @Test
    void chaqueEcritureSauvegardeLAncienneVersion() throws IOException {
        store.save(liste("première"));
        store.save(liste("deuxième"));

        assertTrue(Files.readString(sauvegarde, StandardCharsets.UTF_8).contains("première"));
        assertTrue(Files.readString(fichier, StandardCharsets.UTF_8).contains("deuxième"));
    }

    @Test
    void unFichierCorrompuEstRemplaceParLaSauvegarde() throws IOException {
        store.save(liste("première"));
        store.save(liste("deuxième"));
        Files.writeString(fichier, "ceci n'est pas du json {{{", StandardCharsets.UTF_8);

        List<ContentItem> relus = store.load();

        assertEquals("première", relus.get(0).getText());
        assertTrue(Files.readString(fichier, StandardCharsets.UTF_8).contains("première")); // fichier réparé
    }

    @Test
    void unFichierCorrompuSansSauvegardeDonneUneListeVide() throws IOException {
        Files.writeString(fichier, "[[[", StandardCharsets.UTF_8);

        assertTrue(store.load().isEmpty());
    }

    @Test
    void unJsonValideMaisIncompletEstConsidereCommeCorrompu() throws IOException {
        store.save(liste("bonne version"));
        store.save(liste("autre version"));
        Files.writeString(fichier, "[{\"id\":\"1\"}]", StandardCharsets.UTF_8);   // pas de type ni de texte

        assertEquals("bonne version", store.load().get(0).getText());
    }

    @Test
    void desOctetsQuiNeSontPasDeLUtf8SontConsiderescommeCorrompus() throws IOException {
        store.save(liste("bonne version"));
        store.save(liste("autre version"));
        Files.write(fichier, new byte[] {(byte) 0xC3, (byte) 0x28, (byte) 0xFF});

        assertEquals("bonne version", store.load().get(0).getText());
    }

    @Test
    void uneEcritureNEcraseJamaisUneBonneSauvegardeParUnFichierCorrompu() throws IOException {
        store.save(liste("A"));
        store.save(liste("B"));                       // sauvegarde = A
        Files.writeString(fichier, "corrompu", StandardCharsets.UTF_8);

        store.save(liste("C"));                       // le fichier courant est mauvais : pas de copie

        assertTrue(Files.readString(sauvegarde, StandardCharsets.UTF_8).contains("\"A\""));
    }
}