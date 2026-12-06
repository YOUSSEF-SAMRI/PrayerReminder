package com.tawkit.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsTransferTest {

    @TempDir
    Path dir;

    private PropertiesConfigService config;
    private Path logFile;
    private SettingsTransfer transfer;

    @BeforeEach
    void setUp() {
        config = new PropertiesConfigService(dir.resolve("config.properties"));
        logFile = dir.resolve("audit.log");
        transfer = new SettingsTransfer(config, new AuditLog(logFile));
    }

    private Path file(String name, String content) throws IOException {
        return Files.writeString(dir.resolve(name), content, StandardCharsets.UTF_8);
    }

    @Test
    void exportContainsSettingsButNeverThePassword() throws IOException {
        config.set("c.theme", "green");
        config.set("c.auth.hash", "secret-hash");
        config.set("c.auth.salt", "secret-salt");
        Path out = dir.resolve("export.properties");

        transfer.export(out);

        String text = Files.readString(out, StandardCharsets.UTF_8);
        assertTrue(text.contains("c.theme=green"), text);
        assertTrue(text.contains("core.schemaVersion=1"), text);
        assertFalse(text.contains("c.auth"), text);
        assertFalse(text.contains("secret"), text);
    }

    @Test
    void exportThenImportRoundTripsIncludingArabicText() throws IOException {
        config.set("c.mosque.name", "مسجد النور");
        config.set("b.rotate.AYAH.sec", "12");
        Path out = dir.resolve("export.properties");
        transfer.export(out);

        PropertiesConfigService other = new PropertiesConfigService(dir.resolve("autre.properties"));
        SettingsTransfer otherTransfer = new SettingsTransfer(other, new AuditLog(dir.resolve("autre.log")));

        assertNull(otherTransfer.importFrom(out));

        assertEquals("مسجد النور", other.get("c.mosque.name", null));
        assertEquals("12", other.get("b.rotate.AYAH.sec", null));
    }

    @Test
    void importReplacesSettingsKeepsThePasswordAndSavesToDisk() throws IOException {
        config.set("c.theme", "dark");
        config.set("c.volume", "10");
        config.set("c.auth.hash", "H");

        String error = transfer.importFrom(file("ok.properties",
                "core.schemaVersion=1\nc.theme=green\nc.mosque.name=Mosquée Al Qods\n"));

        assertNull(error);
        assertEquals("green", config.get("c.theme", null));
        assertEquals("Mosquée Al Qods", config.get("c.mosque.name", null));
        assertEquals("absent", config.get("c.volume", "absent"), "une clé absente du fichier est supprimée");
        assertEquals("H", config.get("c.auth.hash", null), "le mot de passe est conservé");

        PropertiesConfigService reloaded = new PropertiesConfigService(dir.resolve("config.properties"));
        assertEquals("green", reloaded.get("c.theme", null));
        assertEquals("H", reloaded.get("c.auth.hash", null));
    }

    @Test
    void invalidFilesAreRefusedAndChangeNothing() throws IOException {
        config.set("c.theme", "dark");
        config.set("c.auth.hash", "H");
        Map<String, String> before = config.snapshot();

        Map<String, String> bad = new LinkedHashMap<>();
        bad.put("sans-version", "c.theme=green\n");
        bad.put("version-illisible", "core.schemaVersion=abc\nc.theme=green\n");
        bad.put("version-future", "core.schemaVersion=99\nc.theme=green\n");
        bad.put("cle-protegee", "core.schemaVersion=1\nc.theme=green\nc.auth.hash=pirate\n");
        bad.put("cle-inconnue", "core.schemaVersion=1\nc.theme=green\nx.truc=1\n");
        bad.put("unicode-casse", "core.schemaVersion=1\nc.theme=\\u12\n");

        for (Map.Entry<String, String> e : bad.entrySet()) {
            String error = transfer.importFrom(file(e.getKey() + ".properties", e.getValue()));
            assertNotNull(error, e.getKey());
            assertEquals(before, config.snapshot(), e.getKey());
        }
    }

    @Test
    void missingOrOversizedFileIsRefusedAndChangesNothing() throws IOException {
        config.set("c.theme", "dark");
        Map<String, String> before = config.snapshot();
        Path big = dir.resolve("gros.properties");
        Files.write(big, new byte[(int) SettingsTransfer.MAX_BYTES + 1]);

        assertNotNull(transfer.importFrom(dir.resolve("absent.properties")));
        assertNotNull(transfer.importFrom(big));
        assertEquals(before, config.snapshot());
    }

    @Test
    void listenersAreNotifiedOfImportedAndRemovedKeys() throws IOException {
        config.set("c.theme", "dark");
        List<String> seen = new ArrayList<>();
        config.addListener("c.theme", (key, value) -> seen.add(value));

        transfer.importFrom(file("ok.properties", "core.schemaVersion=1\nc.theme=green\n"));
        transfer.factoryReset();

        assertEquals(java.util.Arrays.asList("green", null), seen);
    }

    @Test
    void factoryResetClearsSettingsButKeepsThePassword() {
        config.set("c.theme", "green");
        config.set("a.time.FAJR", "05:30");
        config.set("c.auth.hash", "H");

        transfer.factoryReset();

        assertEquals("absent", config.get("c.theme", "absent"));
        assertEquals("absent", config.get("a.time.FAJR", "absent"));
        assertEquals("H", config.get("c.auth.hash", null));
        PropertiesConfigService reloaded = new PropertiesConfigService(dir.resolve("config.properties"));
        assertEquals("absent", reloaded.get("c.theme", "absent"));
        assertEquals("H", reloaded.get("c.auth.hash", null));
    }

    @Test
    void everyActionIsLoggedWithoutAnyValue() throws IOException {
        config.set("c.mosque.name", "Secret-4242");
        transfer.export(dir.resolve("export.properties"));
        transfer.importFrom(file("ok.properties", "core.schemaVersion=1\nc.theme=green\n"));
        transfer.factoryReset();

        String log = Files.readString(logFile, StandardCharsets.UTF_8);
        assertTrue(log.contains("| EXPORT | -"), log);
        assertTrue(log.contains("| IMPORT | -"), log);
        assertTrue(log.contains("| FACTORY_RESET | -"), log);
        assertFalse(log.contains("4242"), log);
    }
}