package com.tawkit.b.storage;

import com.tawkit.b.model.ContentContext;
import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ContentsTransferTest {

    private static final String VALIDE =
            "[{\"id\":\"1\",\"type\":\"AYAH\",\"text\":\"x\",\"context\":\"ANY\",\"active\":true}]";

    @TempDir
    Path dossier;

    private Path ecrire(String contenu) throws IOException {
        Path fichier = dossier.resolve("import.json");
        Files.writeString(fichier, contenu, StandardCharsets.UTF_8);
        return fichier;
    }

    @Test
    void exporterPuisLireDonneLesMemesContenus() throws IOException {
        ContentItem complet = new ContentItem(ContentType.DHIKR, "سبحان الله", "Source",
                ContentContext.AFTER_PRAYER, 33);
        ContentItem minimal = new ContentItem(ContentType.DUA, "دعاء", null, null, null);
        minimal.setActive(false);
        Path cible = dossier.resolve("export.json");

        ContentsTransfer.export(cible, List.of(complet, minimal));
        ContentsTransfer.ImportResult resultat = ContentsTransfer.read(cible);

        assertTrue(resultat.isOk());
        assertEquals(2, resultat.items().size());
        assertEquals(complet.getId(), resultat.items().get(0).getId());
        assertEquals(33, resultat.items().get(0).getRepetitions());
        assertFalse(resultat.items().get(1).isActive());
        assertEquals(ContentContext.ANY, resultat.items().get(1).getContext());
    }

    @Test
    void lExportEstEnUtf8LisibleEtCreeLeDossierSansLaisserDeBrouillon() throws IOException {
        Path cible = dossier.resolve("sortie").resolve("contents.json");

        ContentsTransfer.export(cible, List.of(new ContentItem(ContentType.AYAH, "بسم", null, null, null)));

        String brut = Files.readString(cible, StandardCharsets.UTF_8);
        assertTrue(brut.contains("بسم"));
        assertFalse(brut.contains("\\u"));
        assertFalse(Files.exists(dossier.resolve("sortie").resolve("contents.json.tmp")));
    }

    @Test
    void exporterUnContenuInvalideEstRefuseEtNEcritRien() {
        ContentItem casse = new ContentItem(ContentType.AYAH, "x", null, null, null);
        casse.setText(null);
        Path cible = dossier.resolve("e.json");

        assertThrows(IllegalArgumentException.class, () -> ContentsTransfer.export(cible, List.of(casse)));
        assertFalse(Files.exists(cible));
    }

    @Test
    void unFichierValideMinimalEstAccepte() throws IOException {
        assertTrue(ContentsTransfer.read(ecrire(VALIDE)).isOk());
    }

    @Test
    void unFichierAbsentOuNulEstRefuse() {
        assertFalse(ContentsTransfer.read(dossier.resolve("absent.json")).isOk());
        assertFalse(ContentsTransfer.read(null).isOk());
    }

    @Test
    void unJsonInvalideEstRefuse() throws IOException {
        ContentsTransfer.ImportResult resultat = ContentsTransfer.read(ecrire("ceci n'est pas du json {{{"));

        assertFalse(resultat.isOk());
        assertNull(resultat.items());
        assertTrue(resultat.error().contains("JSON"));
    }

    @Test
    void unObjetAuLieuDUnTableauEstRefuse() throws IOException {
        assertFalse(ContentsTransfer.read(ecrire("{\"id\":\"1\"}")).isOk());
    }

    @Test
    void uneListeVideOuUnFichierVideEstRefuse() throws IOException {
        assertFalse(ContentsTransfer.read(ecrire("[]")).isOk());
        assertFalse(ContentsTransfer.read(ecrire("")).isOk());
    }

    @Test
    void unContenuSansTexteEstRefuseAvecSonNumero() throws IOException {
        ContentsTransfer.ImportResult resultat = ContentsTransfer.read(
                ecrire("[{\"id\":\"1\",\"type\":\"AYAH\",\"context\":\"ANY\",\"active\":true}]"));

        assertFalse(resultat.isOk());
        assertTrue(resultat.error().contains("n°1"));
    }

    @Test
    void unTypeInconnuEstRefuse() throws IOException {
        assertFalse(ContentsTransfer.read(ecrire(
                "[{\"id\":\"1\",\"type\":\"BIDON\",\"text\":\"x\",\"context\":\"ANY\",\"active\":true}]")).isOk());
    }

    @Test
    void desIdentifiantsEnDoubleSontRefuses() throws IOException {
        ContentsTransfer.ImportResult resultat = ContentsTransfer.read(ecrire(
                "[{\"id\":\"1\",\"type\":\"AYAH\",\"text\":\"x\",\"context\":\"ANY\",\"active\":true},"
                        + "{\"id\":\"1\",\"type\":\"DUA\",\"text\":\"y\",\"context\":\"ANY\",\"active\":true}]"));

        assertFalse(resultat.isOk());
        assertTrue(resultat.error().contains("double"));
    }

    @Test
    void unElementNulEstRefuse() throws IOException {
        assertFalse(ContentsTransfer.read(ecrire("[null]")).isOk());
    }

    @Test
    void desOctetsQuiNeSontPasDeLUtf8SontRefuses() throws IOException {
        Path fichier = dossier.resolve("binaire.json");
        Files.write(fichier, new byte[] {(byte) 0xC3, (byte) 0x28, (byte) 0xFF});

        ContentsTransfer.ImportResult resultat = ContentsTransfer.read(fichier);

        assertFalse(resultat.isOk());
        assertTrue(resultat.error().contains("UTF-8"));
    }

    @Test
    void unFichierTropGrosEstRefuse() throws IOException {
        Path fichier = dossier.resolve("gros.json");
        Files.write(fichier, new byte[(int) ContentsTransfer.MAX_IMPORT_BYTES + 1]);

        ContentsTransfer.ImportResult resultat = ContentsTransfer.read(fichier);

        assertFalse(resultat.isOk());
        assertTrue(resultat.error().contains("gros"));
    }

    @Test
    void unImportRefuseNeRendAucunContenu() throws IOException {
        ContentsTransfer.ImportResult resultat = ContentsTransfer.read(ecrire("[null]"));

        assertNull(resultat.items());
        assertNotNull(resultat.error());
    }
}