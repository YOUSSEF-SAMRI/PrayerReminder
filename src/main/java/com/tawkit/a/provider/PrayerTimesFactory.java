package com.tawkit.a.provider;

import com.tawkit.core.AppClock;
import java.util.function.Function;

/**
 * Fabrique la chaîne complète des fournisseurs d'horaires du module A :
 * manuel ou calculé (a.mode), corrigé (a.adjust / a.fixed), puis la prière du vendredi.
 * L'application et l'onglet admin (validation) utilisent cette même chaîne.
 */
public final class PrayerTimesFactory {

    private PrayerTimesFactory() { }

    public static PrayerTimesProvider create(Function<String, String> config) {
        PrayerTimesProvider manual = new ManualTimesProvider(config);
        PrayerTimesProvider auto = new AutoTimesProvider(new AdhanLibCalculator(), config, AppClock.ZONE);
        PrayerTimesProvider base = new AdjustedTimesProvider(
                new SwitchingTimesProvider(config, manual, auto), config);
        return new FridayTimesProvider(base, config);
    }
}