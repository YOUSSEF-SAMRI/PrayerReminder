package com.tawkit.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FullscreenServiceTest {

    private InMemoryConfig config;
    private List<Boolean> received;
    private FullscreenService service;

    @BeforeEach
    void setUp() {
        config = new InMemoryConfig();
        received = new ArrayList<>();
        service = new FullscreenService(config, received::add);
    }

    @Test
    void defaultIsNormalWindow() {
        assertFalse(service.isFullscreen());
    }

    @Test
    void trueMeansFullscreen() {
        config.set(FullscreenService.KEY_FULLSCREEN, "true");

        assertTrue(service.isFullscreen());
    }

    @Test
    void valueIsReadWithoutCaseOrSpaceSensitivity() {
        config.set(FullscreenService.KEY_FULLSCREEN, " TRUE ");

        assertTrue(service.isFullscreen());
    }

    @Test
    void garbageValueMeansNormalWindow() {
        config.set(FullscreenService.KEY_FULLSCREEN, "oui");

        assertFalse(service.isFullscreen());
    }

    @Test
    void applySendsTheCurrentChoiceToTheWindow() {
        service.apply();
        config.set(FullscreenService.KEY_FULLSCREEN, "true");
        service.apply();

        assertEquals(List.of(false, true), received);
    }
}