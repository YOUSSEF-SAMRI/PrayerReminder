package com.tawkit.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThemesTest {

    @Test
    void atLeastThreeThemesExist() {
        assertTrue(Themes.names().size() >= 3);
        assertTrue(Themes.names().containsAll(java.util.List.of("light", "dark", "green")));
    }

    @Test
    void unknownNameFallsBackToTheDefaultTheme() {
        assertEquals(Themes.DEFAULT, Themes.get("bleu").name());
        assertEquals(Themes.DEFAULT, Themes.get("").name());
    }

    @Test
    void everyThemeKeepsTheTextReadable() {
        for (String name : Themes.names()) {
            Theme t = Themes.get(name);
            assertNotEquals(t.background(), t.foreground(), name);
        }
    }

    @Test
    void defaultThemeNameMatchesTheOneOfTheGeneralTab() {
        assertEquals(GeneralTab.DEFAULT_THEME, Themes.DEFAULT);
    }
}