package com.tawkit.a.service;

import com.tawkit.a.model.Prayer;
import com.tawkit.a.model.PrayerSlot;
import java.time.Duration;
import java.time.ZonedDateTime;

/**
 * Décide quoi afficher à chaque tick. Garde la prochaine prière en mémoire pour ne
 * pas relire la config 4 fois par seconde. Aucune dépendance à Swing.
 */
public final class CountdownController {

    /** Ce que l'écran doit montrer. */
    public record View(Prayer prayer, String text) { }

    private final NextPrayerResolver resolver;
    private PrayerSlot current;
    private ZonedDateTime computedAt;

    public CountdownController(NextPrayerResolver resolver) {
        this.resolver = resolver;
    }

    public View tick(ZonedDateTime now) {
        boolean slotPassed = current != null && !now.isBefore(current.time());
        boolean clockWentBack = computedAt != null && now.isBefore(computedAt);
        if (current == null || slotPassed || clockWentBack) {
            current = resolver.next(now);
            computedAt = now;
        }
        Duration remaining = Duration.between(now, current.time());
        return new View(current.prayer(), CountdownFormatter.format(remaining));
    }

    /** À appeler quand les horaires changent (admin), pour forcer un nouveau calcul. */
    public void invalidate() {
        current = null;
    }
}