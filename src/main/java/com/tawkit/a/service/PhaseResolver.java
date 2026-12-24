package com.tawkit.a.service;

import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Phase;
import com.tawkit.a.model.PhaseState;
import com.tawkit.a.model.Prayer;
import com.tawkit.a.provider.PrayerTimesProvider;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.function.IntSupplier;
import java.util.function.ToIntFunction;

/**
 * Dit dans quelle phase on est à un instant donné (attente de l'iqama, message, écran noir).
 * Sans mémoire : le résultat ne dépend que de {@code now}, donc un redémarrage de
 * l'application en plein délai retrouve le bon écran.
 */
public final class PhaseResolver {

    private final PrayerTimesProvider provider;
    private final ToIntFunction<Prayer> iqamaDelay;
    private final IntSupplier messageSeconds;
    private final IntSupplier blackoutMinutes;

    private final ToIntFunction<Prayer> adhanSeconds;

    /** Sans écran d'adhan. */
    public PhaseResolver(PrayerTimesProvider provider, ToIntFunction<Prayer> iqamaDelay,
                         IntSupplier messageSeconds, IntSupplier blackoutMinutes) {
        this(provider, iqamaDelay, messageSeconds, blackoutMinutes, p -> 0);
    }

    /** @param adhanSeconds durée de l'écran d'adhan de chaque prière (0 = pas d'écran) */
    public PhaseResolver(PrayerTimesProvider provider, ToIntFunction<Prayer> iqamaDelay,
                         IntSupplier messageSeconds, IntSupplier blackoutMinutes,
                         ToIntFunction<Prayer> adhanSeconds) {
        this.adhanSeconds = adhanSeconds;
        this.provider = provider;
        this.iqamaDelay = iqamaDelay;
        this.messageSeconds = messageSeconds;
        this.blackoutMinutes = blackoutMinutes;
    }

    public PhaseState at(ZonedDateTime now) {
        PhaseState best = PhaseState.idle();
        ZonedDateTime bestAdhan = null;
        LocalDate today = now.toLocalDate();

        // La veille aussi : l'iqama d'Isha peut tomber après minuit.
        for (LocalDate date : new LocalDate[] {today.minusDays(1), today}) {
            DayTimes day = provider.timesFor(date);
            for (Prayer p : day.prayers()) {
                int delay = iqamaDelay.applyAsInt(p);
                int adhanLength = p.hasAdhan() ? Math.max(0, adhanSeconds.applyAsInt(p)) : 0;
                if (!p.hasAdhan() || (delay <= 0 && adhanLength == 0)) {
                    continue;                           // pas d'adhan, ou rien à afficher
                }
                LocalTime t = day.get(p);
                if (t == null) {
                    throw new IllegalStateException("Horaire manquant pour " + p + " le " + date);
                }
                ZonedDateTime adhan = ZonedDateTime.of(date, t, now.getZone());
                ZonedDateTime iqama = adhan.plusMinutes(delay);
                ZonedDateTime messageEnd = iqama.plusSeconds(messageSeconds.getAsInt());
                ZonedDateTime blackoutEnd = messageEnd.plusMinutes(blackoutMinutes.getAsInt());
                ZonedDateTime adhanEnd = adhan.plusSeconds(adhanLength);
                if (delay > 0 && adhanEnd.isAfter(iqama)) {
                    adhanEnd = iqama;                   // l'iqama a toujours la priorité
                }
                if (delay <= 0) {
                    blackoutEnd = adhanEnd;             // iqama désactivée : écran d'adhan seul
                }

                if (now.isBefore(adhan) || !now.isBefore(blackoutEnd)) {
                    continue;                           // hors de la fenêtre de cette prière
                }
                if (bestAdhan != null && !adhan.isAfter(bestAdhan)) {
                    continue;                           // une prière plus récente l'emporte
                }
                bestAdhan = adhan;
                if (now.isBefore(adhanEnd)) {
                    best = new PhaseState(Phase.ADHAN, p, adhan, adhanEnd);
                } else if (now.isBefore(iqama)) {
                    best = new PhaseState(Phase.ADHAN_TO_IQAMA, p, adhan, iqama);
                } else if (now.isBefore(messageEnd)) {
                    best = new PhaseState(Phase.IQAMA_MESSAGE, p, iqama, messageEnd);
                } else {
                    best = new PhaseState(Phase.BLACKOUT, p, messageEnd, blackoutEnd);
                }
            }
        }
        return best;
    }
}