package com.tawkit.b.ui;

import org.junit.jupiter.api.Test;

import java.awt.Font;
import java.awt.font.FontRenderContext;

import static org.junit.jupiter.api.Assertions.*;

class TextBannerLayoutTest {

    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);
    private static final Font BASE = new Font(Font.DIALOG, Font.PLAIN, 12);

    @Test
    void unVersetDePlusDe200CaracteresResteDansLaZone() {
        String verset = "نص تجريبي طويل ".repeat(20);
        assertTrue(verset.length() > 200);

        TextBanner.Fitted resultat = TextBanner.fit(verset, BASE, 1200f, 100f, FRC);

        assertTrue(resultat.height() <= 100f, "la hauteur doit tenir dans la zone");
        assertTrue(resultat.lines().size() > 1, "un long verset est coupé en plusieurs lignes");
    }

    @Test
    void unTexteCourtAUneTaillePlusGrandeQuUnTexteLong() {
        TextBanner.Fitted court = TextBanner.fit("نص قصير", BASE, 1200f, 100f, FRC);
        TextBanner.Fitted longTexte = TextBanner.fit("نص تجريبي طويل ".repeat(20), BASE, 1200f, 100f, FRC);

        assertTrue(court.font().getSize2D() > longTexte.font().getSize2D());
    }

    @Test
    void unTexteVideNeDonneAucuneLigne() {
        TextBanner.Fitted resultat = TextBanner.fit("", BASE, 1200f, 100f, FRC);

        assertTrue(resultat.lines().isEmpty());
    }
}