package com.tawkit.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SoundPlayerTest {

    @TempDir
    Path dir;

    @Test
    void fullVolumeIsZeroDecibels() {
        assertEquals(0f, SoundPlayer.gainDb(100, -80f), 0.001f);
    }

    @Test
    void halfVolumeIsAboutMinusSixDecibels() {
        assertEquals(-6.02f, SoundPlayer.gainDb(50, -80f), 0.01f);
    }

    @Test
    void tenPercentIsMinusTwentyDecibels() {
        assertEquals(-20f, SoundPlayer.gainDb(10, -80f), 0.01f);
    }

    @Test
    void zeroVolumeGivesTheMinimumGain() {
        assertEquals(-80f, SoundPlayer.gainDb(0, -80f), 0.001f);
    }

    @Test
    void outOfRangeVolumeIsClamped() {
        assertEquals(0f, SoundPlayer.gainDb(500, -80f), 0.001f);
        assertEquals(-80f, SoundPlayer.gainDb(-5, -80f), 0.001f);
    }

    @Test
    void gainNeverGoesBelowTheLineMinimum() {
        assertTrue(SoundPlayer.gainDb(1, -30f) >= -30f); // 1 % = -40 dB, plafonné à -30
    }

    @Test
    void aFileThatIsNotAudioIsRefusedWithAnIOException() throws IOException {
        Path fake = Files.writeString(dir.resolve("faux.wav"), "ceci n'est pas un son");

        assertThrows(IOException.class, () -> new SoundPlayer().play(fake, 50));
    }
}