package com.tawkit.b.ui;

import java.util.function.IntPredicate;

/** Trouve la plus grande taille de police qui « tient » (recherche par dichotomie). */
public final class FontFitter {

    private FontFitter() {
        // classe utilitaire
    }

    /**
     * @param min  plus petite taille permise
     * @param max  plus grande taille permise
     * @param fits dit si une taille tient dans la zone (suppose : si 40 tient, 30 tient aussi)
     * @return la plus grande taille qui tient ; si aucune ne tient, min
     */
    public static int largestFitting(int min, int max, IntPredicate fits) {
        if (min > max) {
            throw new IllegalArgumentException("min > max : " + min + " > " + max);
        }
        int low = min;
        int high = max;
        int best = min;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            if (fits.test(mid)) {
                best = mid;
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        return best;
    }
}