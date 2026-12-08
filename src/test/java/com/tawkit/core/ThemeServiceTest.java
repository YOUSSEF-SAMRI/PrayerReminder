package com.tawkit.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.LineBorder;
import java.awt.Color;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ThemeServiceTest {

    private InMemoryConfig config;
    private JPanel root;
    private JPanel zone;
    private JLabel label;
    private ThemeService service;

    @BeforeEach
    void setUp() {
        config = new InMemoryConfig();
        root = new JPanel();
        zone = new JPanel();
        zone.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        label = new JLabel("test");
        zone.add(label);
        root.add(zone);
        service = new ThemeService(config, root);
    }

    @Test
    void applyPaintsPanelsLabelsAndZoneBorders() {
        config.set(GeneralTab.KEY_THEME, "green");

        service.apply();

        Theme green = Themes.get("green");
        assertEquals(green.background(), root.getBackground());
        assertEquals(green.background(), zone.getBackground());
        assertEquals(green.foreground(), label.getForeground());
        assertEquals(green.border(), ((LineBorder) zone.getBorder()).getLineColor());
    }

    @Test
    void changingThemeRepaintsWithTheNewColors() {
        config.set(GeneralTab.KEY_THEME, "light");
        service.apply();
        config.set(GeneralTab.KEY_THEME, "dark");

        service.apply();

        assertEquals(Themes.get("dark").background(), root.getBackground());
        assertEquals(Themes.get("dark").foreground(), label.getForeground());
    }

    @Test
    void unknownThemeFallsBackToTheDefault() {
        config.set(GeneralTab.KEY_THEME, "bleu");

        service.apply();

        assertEquals(Themes.get(Themes.DEFAULT).background(), root.getBackground());
    }

    @Test
    void emptyConfigUsesTheDefaultTheme() {
        service.apply();

        assertEquals(Themes.get(Themes.DEFAULT), service.current());
    }

    @Test
    void zoneBorderThicknessIsKept() {
        zone.setBorder(BorderFactory.createLineBorder(Color.GRAY, 3));

        service.apply();

        assertEquals(3, ((LineBorder) zone.getBorder()).getThickness());
    }
}