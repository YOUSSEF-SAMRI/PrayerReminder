package com.tawkit.a.ui;

import com.tawkit.a.model.Prayer;

/** Une colonne du tableau : ce qu'on affiche, prêt à l'emploi. */
public record PrayerRow(Prayer prayer, String name, String time, boolean highlighted) { }