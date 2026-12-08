package com.tawkit.b.rotation;

import com.tawkit.a.model.Prayer;
import com.tawkit.b.model.ContentContext;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** Dit quel contexte de dua est actif : ANY, AFTER_ADHAN ou BEFORE_IQAMA. */
public class PrayerContextTracker {

    private final Clock clock;
    private final Duration afterAdhanDuration;
    private final Duration maxDuration;

    private Instant adhanAt;   // null = aucune prière en cours

    /**
     * @param afterAdhanDuration durée du contexte AFTER_ADHAN
     * @param maxDuration        durée maximale avant retour à ANY si l'iqama n'arrive pas
     */
    public PrayerContextTracker(Clock clock, Duration afterAdhanDuration, Duration maxDuration) {
        this.clock = Objects.requireNonNull(clock, "clock obligatoire");
        this.afterAdhanDuration = Objects.requireNonNull(afterAdhanDuration, "afterAdhanDuration obligatoire");
        this.maxDuration = Objects.requireNonNull(maxDuration, "maxDuration obligatoire");
        if (afterAdhanDuration.isNegative() || afterAdhanDuration.compareTo(maxDuration) > 0) {
            throw new IllegalArgumentException("il faut 0 <= afterAdhanDuration <= maxDuration");
        }
    }

    /** À appeler à l'événement PRAYER_TIME. Une prière sans adhan (Shuruq) est ignorée. */
    public synchronized void onPrayerTime(Prayer prayer) {
        Objects.requireNonNull(prayer, "prayer obligatoire");
        if (!prayer.hasAdhan()) {
            return;
        }
        adhanAt = clock.instant();
    }

    /** À appeler à l'événement IQAMA : fin de la période des duas. */
    public synchronized void onIqama() {
        adhanAt = null;
    }

    /** Le contexte à utiliser maintenant pour choisir une dua. */
    public synchronized ContentContext currentContext() {
        if (adhanAt == null) {
            return ContentContext.ANY;
        }
        Duration elapsed = Duration.between(adhanAt, clock.instant());
        if (elapsed.isNegative() || elapsed.compareTo(maxDuration) >= 0) {
            return ContentContext.ANY;          // horloge reculée, ou iqama manquée
        }
        return elapsed.compareTo(afterAdhanDuration) < 0
                ? ContentContext.AFTER_ADHAN
                : ContentContext.BEFORE_IQAMA;
    }
}