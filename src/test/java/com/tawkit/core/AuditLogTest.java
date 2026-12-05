package com.tawkit.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuditLogTest {

    @TempDir
    Path dir;

    private Path file;
    private AuditLog audit;

    @BeforeEach
    void setUp() {
        file = dir.resolve("sous-dossier").resolve("audit.log");
        Clock clock = Clock.fixed(Instant.parse("2026-12-05T14:30:12Z"), ZoneOffset.UTC);
        audit = new AuditLog(file, clock);
    }

    private List<String> lines() throws IOException {
        return Files.readAllLines(file, StandardCharsets.UTF_8);
    }

    @Test
    void writesDateActionAndKey() throws IOException {
        audit.log("SET", "c.theme");

        assertEquals(List.of("2026-12-05 14:30:12 | SET | c.theme"), lines());
    }

    @Test
    void createsMissingFolders() throws IOException {
        audit.log("SET", "c.theme");

        assertTrue(Files.exists(file));
    }

    @Test
    void eachCallAppendsOneLine() throws IOException {
        audit.log("SET", "c.theme");
        audit.log("SET", "c.volume");
        audit.log("LOGIN_OK", null);

        assertEquals(3, lines().size());
        assertTrue(lines().get(2).endsWith("| LOGIN_OK | -"));
    }

    @Test
    void existingLogIsNeverOverwritten() throws IOException {
        audit.log("SET", "c.theme");
        new AuditLog(file).log("SET", "c.volume"); // nouvelle instance, même fichier

        assertEquals(2, lines().size());
    }

    @Test
    void cannotForgeFakeLines() throws IOException {
        audit.log("SET", "c.theme\n2026-01-01 00:00:00 | LOGIN_OK | -");

        assertEquals(1, lines().size());
        assertFalse(lines().get(0).contains("|  LOGIN_OK"));
    }

    @Test
    void keepsArabicAndAccentsInUtf8() throws IOException {
        audit.log("SET", "b.contenu.دعاء.é");

        assertTrue(lines().get(0).contains("b.contenu.دعاء.é"));
    }
}