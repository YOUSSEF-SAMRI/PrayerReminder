package com.tawkit.b.ui;

import com.tawkit.core.ConfigService;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Police du texte arabe : Amiri (libre, intégrée au jar) par défaut, ou une police installée choisie par l'admin. */
public final class ArabicFonts {

    /** Clé de configuration : nom de la police du texte arabe. */
    public static final String KEY = "b.font.text";
    public static final String BUNDLED_NAME = "Amiri";

    private static final String RESOURCE = "/b/fonts/Amiri-Regular.ttf";
    private static final Set<String> LOGICAL_FONTS = Set.of(
            Font.DIALOG, Font.SANS_SERIF, Font.SERIF, Font.MONOSPACED, Font.DIALOG_INPUT);

    private static Font bundled;

    private ArabicFonts() {
        // classe utilitaire
    }

    /** Police intégrée au jar. Vide si le fichier est absent ou illisible. */
    private static synchronized Optional<Font> bundled() {
        if (bundled == null) {
            try (InputStream in = ArabicFonts.class.getResourceAsStream(RESOURCE)) {
                if (in == null) {
                    System.err.println("Police : ressource manquante " + RESOURCE);
                    return Optional.empty();
                }
                bundled = Font.createFont(Font.TRUETYPE_FONT, in);
            } catch (FontFormatException | IOException e) {
                System.err.println("Police : " + e.getMessage());
                return Optional.empty();
            }
        }
        return Optional.of(bundled);
    }

    /**
     * Police à utiliser pour ce nom. Nom vide, « Amiri » ou inconnu : la police intégrée,
     * ce qui donne le même rendu sous Windows et sous Linux.
     */
    public static Font resolve(String name) {
        String wanted = (name == null || name.isBlank()) ? BUNDLED_NAME : name.trim();
        if (!BUNDLED_NAME.equalsIgnoreCase(wanted) && isAvailable(wanted)) {
            return new Font(wanted, Font.PLAIN, 12);
        }
        return bundled().orElseGet(() -> new Font(Font.DIALOG, Font.PLAIN, 12));
    }

    public static Font forConfig(ConfigService config) {
        return resolve(config.get(KEY, BUNDLED_NAME));
    }

    /** Choix proposés à l'admin : Amiri d'abord, puis les polices installées qui savent écrire l'arabe. */
    public static List<String> choices() {
        List<String> names = new ArrayList<>();
        names.add(BUNDLED_NAME);
        for (String family : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) {
            if (!BUNDLED_NAME.equalsIgnoreCase(family) && new Font(family, Font.PLAIN, 12).canDisplay('\u0627')) {
                names.add(family);
            }
        }
        return names;
    }

    private static boolean isAvailable(String name) {
        if (LOGICAL_FONTS.contains(name)) {
            return true;
        }
        for (String family : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) {
            if (family.equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }
}