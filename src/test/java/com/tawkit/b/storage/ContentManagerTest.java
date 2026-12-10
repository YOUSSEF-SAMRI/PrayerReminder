package com.tawkit.b.storage;

import com.tawkit.b.model.ContentItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ContentManagerTest {

    @TempDir
    Path dossier;

    private Path fichier;

    @BeforeEach
    void preparer() {
        fichier = dossier.resolve("contents.json");
    }

    private ContentManager nouveau() {
        return new ContentManager(new ContentFileStore(fichier));
    }

    @Test
    void auPremierLancementLeFichierEstCreeAvecLesContenusParDefaut() throws IOException {
        ContentManager manager = nouveau();

        manager.start();

        assertTrue(Files.exists(fichier));
        assertEquals(DefaultContents.load().size(), manager.getRepository().findAll().size());
    }

    @Test
    void lesModificationsSontConserveesAuLancementSuivant() throws IOException {
        ContentManager premier = nouveau();
        premier.start();
        ContentItem item = premier.getRepository().findAll().get(0);
        item.setActive(false);
        premier.saveChanges();

        ContentManager second = nouveau();
        second.start();

        ContentItem relu = second.getRepository().findById(item.getId()).orElseThrow();
        assertFalse(relu.isActive());
    }

    @Test
    void unFichierCorrompuSansSauvegardeRepartDesContenusParDefaut() throws IOException {
        Files.writeString(fichier, "{{{ pas du json", StandardCharsets.UTF_8);
        ContentManager manager = nouveau();

        manager.start();

        assertFalse(manager.getRepository().findAll().isEmpty());
    }
}