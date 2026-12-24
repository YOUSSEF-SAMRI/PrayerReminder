package com.tawkit.a.ui;

import com.tawkit.a.config.AConfig;
import com.tawkit.a.model.Prayer;
import java.awt.Color;
import java.util.function.Function;

/** Apparence de l'écran d'adhan d'une prière. */
public record AdhanStyle(Color background, Color foreground, String image, String message) {

    /** Couleurs par défaut : une ambiance différente pour chaque prière. */
    public static Color defaultBackground(Prayer prayer) {
        return new Color(switch (prayer) {
            case FAJR -> 0x14213D;      // bleu de l'aube
            case DHUHR -> 0x0B5563;     // bleu-vert du plein jour
            case ASR -> 0x7A4A12;       // ambre de l'après-midi
            case MAGHRIB -> 0x6A1E3A;   // rouge du couchant
            case ISHA -> 0x0D0D2B;      // nuit
            case JUMUA -> 0x0B3D2E;     // vert du vendredi
            case SHURUQ -> 0x101820;
        });
    }

    public static Color defaultForeground(Prayer prayer) {
        return new Color(prayer == Prayer.JUMUA ? 0xFFD54F : 0xFFFFFF);
    }

    public static AdhanStyle from(Prayer prayer, Function<String, String> reader) {
        return new AdhanStyle(
                color(reader.apply(AConfig.adhanKey(prayer, "bg")), defaultBackground(prayer)),
                color(reader.apply(AConfig.adhanKey(prayer, "fg")), defaultForeground(prayer)),
                text(reader.apply(AConfig.adhanKey(prayer, "image"))),
                text(reader.apply(AConfig.adhanKey(prayer, "message"))));
    }

    /** « #RRGGBB » ; toute autre valeur donne la couleur par défaut. */
    static Color color(String value, Color fallback) {
        String v = text(value);
        return v.matches("#[0-9a-fA-F]{6}") ? Color.decode(v) : fallback;
    }

    private static String text(String value) {
        return value == null ? "" : value.trim();
    }
}