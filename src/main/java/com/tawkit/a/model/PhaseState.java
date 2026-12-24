package com.tawkit.a.model;

import java.time.ZonedDateTime;

/** L'état de l'écran à un instant donné : la phase, la prière, et quand elle finit. */
public record PhaseState(Phase phase, Prayer prayer, ZonedDateTime start, ZonedDateTime end) {

    public static PhaseState idle() {
        return new PhaseState(Phase.IDLE, null, null, null);
    }
}