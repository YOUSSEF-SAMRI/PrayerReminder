package com.tawkit.core;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LanguageServiceTest {

    private InMemoryConfig config;
    private JPanel root;
    private JLabel child;
    private LanguageService service;

    @BeforeEach
    void setUp() {
        config = new InMemoryConfig();
        root = new JPanel();
        child = new JLabel("test");
        root.add(child);
        service = new LanguageService(new I18n(config), root);
    }

    @AfterEach
    void restoreFrench() {
        config.set(GeneralTab.KEY_LANG, "fr");
        service.apply();
    }

    @Test
    void arabicOrientsTheWholeTreeRightToLeft() {
        config.set(GeneralTab.KEY_LANG, "ar");

        service.apply();

        assertFalse(root.getComponentOrientation().isLeftToRight());
        assertFalse(child.getComponentOrientation().isLeftToRight(), "les enfants suivent");
    }

    @Test
    void frenchAndEnglishAreLeftToRight() {
        config.set(GeneralTab.KEY_LANG, "ar");
        service.apply();
        config.set(GeneralTab.KEY_LANG, "en");

        service.apply();

        assertTrue(root.getComponentOrientation().isLeftToRight());
        assertTrue(child.getComponentOrientation().isLeftToRight());
    }

    @Test
    void dialogButtonsFollowTheLanguage() {
        config.set(GeneralTab.KEY_LANG, "ar");
        service.apply();
        assertEquals("نعم", UIManager.get("OptionPane.yesButtonText"));

        config.set(GeneralTab.KEY_LANG, "en");
        service.apply();
        assertEquals("Yes", UIManager.get("OptionPane.yesButtonText"));
    }
}