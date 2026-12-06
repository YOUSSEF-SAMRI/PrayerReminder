package com.tawkit.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.ComponentOrientation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class I18nTest {

    private InMemoryConfig config;
    private I18n i18n;

    @BeforeEach
    void setUp() {
        config = new InMemoryConfig();
        i18n = new I18n(config);
    }

    @Test
    void allLanguagesHaveExactlyTheSameKeys() {
        assertFalse(i18n.keys("fr").isEmpty());
        assertEquals(i18n.keys("fr"), i18n.keys("en"));
        assertEquals(i18n.keys("fr"), i18n.keys("ar"));
    }

    @Test
    void noTextIsEmptyInAnyLanguage() {
        for (String lang : I18n.LANGUAGES) {
            config.set(GeneralTab.KEY_LANG, lang);
            for (String key : i18n.keys(lang)) {
                assertFalse(i18n.t(key).isBlank(), lang + " : " + key);
            }
        }
    }

    @Test
    void textFollowsTheConfiguredLanguage() {
        config.set(GeneralTab.KEY_LANG, "fr");
        assertEquals("Enregistrer", i18n.t("admin.save"));
        config.set(GeneralTab.KEY_LANG, "en");
        assertEquals("Save", i18n.t("admin.save"));
        config.set(GeneralTab.KEY_LANG, "ar");
        assertEquals("حفظ", i18n.t("admin.save"));
    }

    @Test
    void emptyOrUnknownLanguageFallsBackToFrench() {
        assertEquals("Enregistrer", i18n.t("admin.save"));
        config.set(GeneralTab.KEY_LANG, "klingon");
        assertEquals("fr", i18n.lang());
        assertEquals("Enregistrer", i18n.t("admin.save"));
    }

    @Test
    void unknownKeyIsVisibleInsteadOfCrashing() {
        assertEquals("!cle.inconnue!", i18n.t("cle.inconnue"));
    }

    @Test
    void placeholdersAreReplacedAndApostrophesKept() {
        config.set(GeneralTab.KEY_LANG, "fr");

        assertEquals("Trop d'échecs. Réessayez dans 42 s.", i18n.t("access.locked", 42));
        assertTrue(i18n.t("access.tooShort", 8).contains("8"));
    }

    @Test
    void onlyArabicIsRightToLeft() {
        config.set(GeneralTab.KEY_LANG, "ar");
        assertTrue(i18n.isRtl());
        assertEquals(ComponentOrientation.RIGHT_TO_LEFT, i18n.orientation());

        config.set(GeneralTab.KEY_LANG, "fr");
        assertFalse(i18n.isRtl());
        assertEquals(ComponentOrientation.LEFT_TO_RIGHT, i18n.orientation());
    }

    @Test
    void languagesOfTheGeneralTabAreAllTranslated() {
        assertEquals(java.util.List.of("ar", "fr", "en"), I18n.LANGUAGES);
    }
    @Test
    void everyThemeAndEveryLanguageHasATranslatedName() {
        for (String lang : I18n.LANGUAGES) {
            config.set(GeneralTab.KEY_LANG, lang);
            for (String theme : Themes.names()) {
                assertFalse(i18n.t("theme." + theme).startsWith("!"), lang + " : theme." + theme);
            }
            for (String code : I18n.LANGUAGES) {
                assertFalse(i18n.t("lang." + code).startsWith("!"), lang + " : lang." + code);
            }
        }
    }
}