package com.tawkit.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PropertiesConfigServiceTest {

    @TempDir
    Path dir;

    private Path cfg() { return dir.resolve("config.properties"); }

    @Test
    void valeurParDefaut() {
        PropertiesConfigService c = new PropertiesConfigService(cfg());
        assertEquals("vert", c.get("c.theme", "vert"));
        c.setDefault("c.volume", "50");
        assertEquals(50, c.getInt("c.volume", 0));
    }

    @Test
    void getIntInvalideRetourneLeDefaut() {
        PropertiesConfigService c = new PropertiesConfigService(cfg());
        c.set("c.volume", "abc");
        assertEquals(30, c.getInt("c.volume", 30));
    }

    @Test
    void sauvegardePuisRelecture() {
        PropertiesConfigService c = new PropertiesConfigService(cfg());
        c.set("c.mosqueName", "مسجد النور");
        c.set("c.volume", "70");
        c.save();

        PropertiesConfigService c2 = new PropertiesConfigService(cfg());
        assertEquals("مسجد النور", c2.get("c.mosqueName", ""));
        assertEquals(70, c2.getInt("c.volume", 0));
    }

    @Test
    void listenerRecoitSeulementSonPrefixe() {
        PropertiesConfigService c = new PropertiesConfigService(cfg());
        List<String> recu = new ArrayList<>();
        c.addListener("c.", (k, v) -> recu.add(k + "=" + v));

        c.set("c.theme", "nuit");
        c.set("a.iqama.FAJR", "15");

        assertEquals(List.of("c.theme=nuit"), recu);
    }

    @Test
    void fichierTemporaireResteIgnore() throws Exception {
        PropertiesConfigService c = new PropertiesConfigService(cfg());
        c.set("c.volume", "70");
        c.save();
        // simule une coupure pendant l'écriture : un .tmp à moitié écrit traîne
        Files.writeString(dir.resolve("config.properties.tmp"), "c.volu", StandardCharsets.UTF_8);

        PropertiesConfigService c2 = new PropertiesConfigService(cfg());
        assertEquals(70, c2.getInt("c.volume", 0));
    }

    @Test
    void fichierCorrompuRestaureLaSauvegarde() throws Exception {
        PropertiesConfigService c = new PropertiesConfigService(cfg());
        c.set("c.volume", "50");
        c.save();
        c.set("c.volume", "70");
        c.save(); // le .bak contient maintenant 50
        Files.writeString(cfg(), "n'importe quoi", StandardCharsets.UTF_8);

        PropertiesConfigService c2 = new PropertiesConfigService(cfg());
        assertEquals(50, c2.getInt("c.volume", 0));
    }

    @Test
    void versionDuSchemaEstEcrite() {
        PropertiesConfigService c = new PropertiesConfigService(cfg());
        c.save();
        PropertiesConfigService c2 = new PropertiesConfigService(cfg());
        assertEquals(PropertiesConfigService.SCHEMA_VERSION,
                c2.getInt(PropertiesConfigService.SCHEMA_KEY, 0));
    }
}