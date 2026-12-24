package com.tawkit.b.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MarqueeMotionTest {

    @Test
    void unTexteArabeSeLitDeDroiteAGauche() {
        assertTrue(MarqueeMotion.isRightToLeft("مرحبا بكم"));
    }

    @Test
    void unTexteFrancaisSeLitDeGaucheADroite() {
        assertFalse(MarqueeMotion.isRightToLeft("Bonjour"));
    }

    @Test
    void lesCaracteresNeutresAuDebutSontIgnores() {
        assertTrue(MarqueeMotion.isRightToLeft("  12 - مرحبا"));
    }

    @Test
    void unDebutLatinSuiviDArabeResteDeGaucheADroite() {
        assertFalse(MarqueeMotion.isRightToLeft("Salam مرحبا"));
    }

    @Test
    void sansLettreOnLitDeGaucheADroite() {
        assertFalse(MarqueeMotion.isRightToLeft(""));
        assertFalse(MarqueeMotion.isRightToLeft("123 !?"));
    }

    @Test
    void unTexteDeGaucheADroiteEntreParLaDroiteEtSortParLaGauche() {
        assertEquals(1000, MarqueeMotion.leftEdge(false, 500, 1000, 100, 0), 1e-9);
        assertFalse(MarqueeMotion.isFinished(false, 500, 1000, 100, 14.99));
        assertTrue(MarqueeMotion.isFinished(false, 500, 1000, 100, 15.0));
    }

    @Test
    void unTexteArabeEntreParLaGaucheEtSortParLaDroite() {
        assertEquals(-500, MarqueeMotion.leftEdge(true, 500, 1000, 100, 0), 1e-9);
        assertFalse(MarqueeMotion.isFinished(true, 500, 1000, 100, 14.99));
        assertTrue(MarqueeMotion.isFinished(true, 500, 1000, 100, 15.0));
    }

    @Test
    void laDureeDeTraverseeEstLaDistanceDiviseeParLaVitesse() {
        assertEquals(15.0, MarqueeMotion.durationSeconds(500, 1000, 100), 1e-9);
    }

    @Test
    void lePasEstRegulierPendantUneHeureSansDependreDuNombreDImages() {
        double vitesse = 80;
        double pas = 1.0 / 60;
        double precedente = MarqueeMotion.leftEdge(false, 3000, 1920, vitesse, 0);
        for (int image = 1; image <= 60 * 60 * 60; image++) {          // une heure à 60 images par seconde
            double x = MarqueeMotion.leftEdge(false, 3000, 1920, vitesse, image * pas);
            assertEquals(vitesse * pas, precedente - x, 1e-6, "saut à l'image " + image);
            precedente = x;
        }
        // Si des images sont sautées, le texte rattrape exactement sa place.
        double deuxImagesSautees = MarqueeMotion.leftEdge(false, 3000, 1920, vitesse, 10.0)
                - MarqueeMotion.leftEdge(false, 3000, 1920, vitesse, 10.5);
        assertEquals(vitesse * 0.5, deuxImagesSautees, 1e-9);
    }

    @Test
    void laVitesseEstBornee() {
        assertEquals(10, MarqueeMotion.clampSpeed(0));
        assertEquals(10, MarqueeMotion.clampSpeed(-5));
        assertEquals(80, MarqueeMotion.clampSpeed(80));
        assertEquals(500, MarqueeMotion.clampSpeed(9999));
    }
}