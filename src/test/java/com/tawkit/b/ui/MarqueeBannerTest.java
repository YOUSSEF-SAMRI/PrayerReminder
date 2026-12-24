package com.tawkit.b.ui;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class MarqueeBannerTest {

    private final AtomicReference<List<String>> messages = new AtomicReference<>(List.of());
    private final AtomicInteger speedReads = new AtomicInteger();
    private final MarqueeBanner banner = new MarqueeBanner(messages::get, () -> {
        speedReads.incrementAndGet();
        return 120;
    });

    @AfterEach
    void arreter() {
        banner.stop();
    }

    @Test
    void sansMessageLaBandeEstCachee() {
        banner.start();

        assertFalse(banner.isVisible());
        assertNull(banner.currentText());
    }

    @Test
    void avecDesMessagesLaBandeEstVisible() {
        messages.set(List.of("مرحبا بكم", "Réunion après la prière"));

        banner.start();

        assertTrue(banner.isVisible());
        assertEquals("مرحبا بكم", banner.currentText());
    }

    @Test
    void lesMessagesPassentUnAUnEnBoucle() {
        messages.set(List.of("un", "deux"));
        banner.start();

        banner.advance();
        assertEquals("deux", banner.currentText());
        banner.advance();
        assertEquals("un", banner.currentText());
    }

    @Test
    void lesMessagesVidesSontIgnoresEtLesEspacesNettoyes() {
        messages.set(List.of("  ", "", "Seul  message\n  actif "));

        banner.start();

        assertEquals("Seul message actif", banner.currentText());
    }

    @Test
    void desMessagesBlancsSeulsLaissentLaBandeCachee() {
        messages.set(List.of("   "));

        banner.start();

        assertFalse(banner.isVisible());
    }

    @Test
    void laListeEstRelueAChaqueFinDeMessage() {
        messages.set(List.of("un"));
        banner.start();
        assertTrue(banner.isVisible());

        messages.set(List.of());
        banner.advance();
        assertFalse(banner.isVisible());

        messages.set(List.of("nouveau"));
        banner.advance();
        assertTrue(banner.isVisible());
        assertEquals("nouveau", banner.currentText());
    }

    @Test
    void laVitesseEstLueAuDebutDeChaqueMessage() {
        messages.set(List.of("un", "deux"));
        banner.start();
        int auDemarrage = speedReads.get();

        banner.advance();

        assertEquals(auDemarrage + 1, speedReads.get());
    }
}