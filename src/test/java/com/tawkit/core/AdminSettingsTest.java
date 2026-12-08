package com.tawkit.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminSettingsTest {

    @TempDir
    Path dir;

    private InMemoryConfig config;
    private Path logFile;
    private AdminSettings settings;

    @BeforeEach
    void setUp() {
        config = new InMemoryConfig();
        logFile = dir.resolve("audit.log");
        settings = new AdminSettings(config, new AuditLog(logFile));
    }

    private String log() throws IOException {
        return Files.exists(logFile) ? Files.readString(logFile, StandardCharsets.UTF_8) : "";
    }

    @Test
    void changedKeyIsWrittenSavedAndLogged() throws IOException {
        config.set("c.theme", "dark");

        List<String> changed = settings.apply(Map.of("c.theme", "light"));

        assertEquals(List.of("c.theme"), changed);
        assertEquals("light", config.get("c.theme", null));
        assertEquals(1, config.saveCount);
        assertTrue(log().contains("| SET | c.theme"));
    }

    @Test
    void oneLogLinePerChangedKey() throws IOException {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("c.theme", "light");
        values.put("c.volume", "50");

        settings.apply(values);

        assertEquals(2L, log().lines().count());
    }

    @Test
    void unchangedValueIsNotLoggedNorSaved() throws IOException {
        config.set("c.theme", "dark");

        List<String> changed = settings.apply(Map.of("c.theme", "dark"));

        assertTrue(changed.isEmpty());
        assertEquals(0, config.saveCount);
        assertEquals("", log());
    }

    @Test
    void valuesNeverAppearInTheLog() throws IOException {
        settings.apply(Map.of("c.mosque.name", "Mosquée-Secrète-4242"));

        assertFalse(log().contains("Secrète"));
        assertFalse(log().contains("4242"));
    }

    @Test
    void protectedAuthKeysAreRefusedAndNothingIsWritten() throws IOException {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("c.theme", "light");
        values.put("c.auth.hash", "pirate");

        assertThrows(IllegalArgumentException.class, () -> settings.apply(values));

        assertEquals(null, config.get("c.theme", null), "tout ou rien : rien n'est écrit");
        assertEquals(null, config.get("c.auth.hash", null));
        assertEquals("", log());
    }

    @Test
    void cancelLeavesEverythingUntouched() throws IOException {
        // Annuler = ne jamais appeler apply(). La config et le journal restent intacts.
        config.set("c.theme", "dark");

        assertEquals("dark", config.get("c.theme", null));
        assertEquals(0, config.saveCount);
        assertEquals("", log());
    }
}