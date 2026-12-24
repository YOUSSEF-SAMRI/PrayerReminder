package com.tawkit.b.ui;

import org.junit.jupiter.api.Test;

import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ArabicFontsTest {

    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);

    @Test
    void laPoliceIntegreeEstChargeeDepuisLeJar() {
        assertEquals("Amiri", ArabicFonts.resolve("Amiri").getFamily());
    }

    @Test
    void laPoliceIntegreeSaitEcrireLArabe() {
        assertEquals(-1, ArabicFonts.resolve("Amiri").canDisplayUpTo("نص تجريبي طويل"));
    }

    @Test
    void unNomVideNulOuInconnuDonneLaPoliceIntegree() {
        assertEquals("Amiri", ArabicFonts.resolve(null).getFamily());
        assertEquals("Amiri", ArabicFonts.resolve("   ").getFamily());
        assertEquals("Amiri", ArabicFonts.resolve("PoliceQuiNExistePas").getFamily());
        assertEquals("Amiri", ArabicFonts.resolve("amiri").getFamily());
    }

    @Test
    void unePoliceLogiqueDuSystemeEstAcceptee() {
        assertEquals("Dialog", ArabicFonts.resolve("Dialog").getFamily());
    }

    @Test
    void lesChoixCommencentParAmiriSansDoublon() {
        List<String> choices = ArabicFonts.choices();

        assertEquals("Amiri", choices.get(0));
        assertEquals(choices.size(), choices.stream().distinct().count());
    }

    @Test
    void unVersetDePlusDe200CaracteresResteLisibleAvecAmiri() {
        String verset = "نص تجريبي طويل ".repeat(20);
        assertTrue(verset.length() > 200);

        TextBanner.Fitted resultat = TextBanner.fit(verset, ArabicFonts.resolve("Amiri"), 1200f, 100f, FRC);

        assertTrue(resultat.height() <= 100f);
        assertTrue(resultat.lines().size() > 1);
    }
}