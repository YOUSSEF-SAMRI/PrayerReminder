package com.tawkit.b.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FontFitterTest {

    @Test
    void siToutTientOnPrendLaTailleMax() {
        assertEquals(64, FontFitter.largestFitting(14, 64, size -> true));
    }

    @Test
    void siRienNeTientOnPrendLaTailleMin() {
        assertEquals(14, FontFitter.largestFitting(14, 64, size -> false));
    }

    @Test
    void onTrouveLaPlusGrandeTailleQuiTient() {
        assertEquals(37, FontFitter.largestFitting(14, 64, size -> size <= 37));
    }

    @Test
    void plusLeTexteEstLongPlusLaTailleDiminue() {
        // Simulation : une taille tient si taille x nombre de caractères <= 12000
        int court = FontFitter.largestFitting(14, 64, size -> size * 100 <= 12000);
        int long300 = FontFitter.largestFitting(14, 64, size -> size * 300 <= 12000);

        assertEquals(64, court);
        assertEquals(40, long300);
    }

    @Test
    void minPlusGrandQueMaxEstRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> FontFitter.largestFitting(20, 10, size -> true));
    }
}