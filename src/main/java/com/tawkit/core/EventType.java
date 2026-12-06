package com.tawkit.core;

public enum EventType {
    PRAYER_TIME,     // heure exacte de la prière (adhan)
    BEFORE_PRAYER,   // N minutes avant une prière
    IQAMA,           // fin du délai après l'adhan
    PRAYER_END,      // fin de l'écran noir
    MIDNIGHT,
    LAST_THIRD,
    DAY_CHANGED
}