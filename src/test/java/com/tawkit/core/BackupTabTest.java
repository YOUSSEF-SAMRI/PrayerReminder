package com.tawkit.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.GraphicsEnvironment;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class BackupTabTest {

    @TempDir
    Path dir;

    @Test
    void tabHasNoValueToSaveBecauseItsButtonsActImmediately() {
        assumeFalse(GraphicsEnvironment.isHeadless());
        PropertiesConfigService config = new PropertiesConfigService(dir.resolve("config.properties"));
        BackupTab tab = new BackupTab(new SettingsTransfer(config, new AuditLog(dir.resolve("audit.log"))),
                new I18n(config));
        tab.load(config);

        assertEquals("Sauvegarde", tab.getTitle());
        assertEquals(0, tab.getValues().size());
        assertNull(tab.validate());
    }
}