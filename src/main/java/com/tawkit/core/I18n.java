package com.tawkit.core;

import javax.swing.SwingUtilities;
import java.awt.ComponentOrientation;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/**
 * Traduction des textes de l'application (tâche C10) : arabe, français, anglais.
 *
 * <p>La langue est lue dans {@code c.lang} <b>à chaque appel</b> : un changement dans
 * l'admin est vu tout de suite. Les textes sont dans {@code /i18n/messages_<langue>.properties}
 * (UTF-8). Une clé absente de la langue choisie est cherchée en français ; si elle manque
 * partout, {@link #t} renvoie {@code !clé!} : la faute se voit à l'écran au lieu de planter.
 *
 * <p><b>Pour les autres modules :</b> ajouter vos textes dans les trois fichiers, avec un
 * préfixe par module ({@code a.}, {@code b.}), puis écrire {@code i18n.t("a.table.title")}
 * au lieu d'un texte en dur.
 */
public class I18n {

    /** Langues proposées, dans l'ordre de l'onglet « Général ». */
    public static final List<String> LANGUAGES = List.of("ar", "fr", "en");

    /** Langue utilisée quand la langue choisie est inconnue ou n'a pas le texte. */
    static final String FALLBACK = "fr";

    private final ConfigService config;
    private final Map<String, Properties> bundles = new HashMap<>();
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    public I18n(ConfigService config) {
        this.config = config;
        for (String lang : LANGUAGES) {
            bundles.put(lang, load(lang));
        }
        // La notification peut arriver depuis n'importe quel thread : on repasse par Swing.
        config.addListener(GeneralTab.KEY_LANG, (key, value) -> SwingUtilities.invokeLater(this::fireChanged));
    }

    /** @return la langue active : « ar », « fr » ou « en » (le français si la valeur est inconnue) */
    public String lang() {
        String lang = config.get(GeneralTab.KEY_LANG, GeneralTab.DEFAULT_LANG).trim();
        return LANGUAGES.contains(lang) ? lang : FALLBACK;
    }

    /** @return vrai si la langue active s'écrit de droite à gauche (l'arabe) */
    public boolean isRtl() {
        return "ar".equals(lang());
    }

    /** @return l'orientation des composants Swing pour la langue active */
    public ComponentOrientation orientation() {
        return isRtl() ? ComponentOrientation.RIGHT_TO_LEFT : ComponentOrientation.LEFT_TO_RIGHT;
    }

    /**
     * Renvoie le texte de la clé dans la langue active.
     *
     * @param args valeurs qui remplacent {@code {0}}, {@code {1}}... dans le texte
     */
    public String t(String key, Object... args) {
        String text = bundles.get(lang()).getProperty(key);
        if (text == null) {
            text = bundles.get(FALLBACK).getProperty(key);
        }
        if (text == null) {
            return "!" + key + "!";
        }
        // Remplacement simple (pas MessageFormat : il casserait les apostrophes de « l'iqama »).
        for (int i = 0; i < args.length; i++) {
            text = text.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return text;
    }

    /** Appelle {@code listener} (sur le thread Swing) à chaque changement de langue. */
    public void addChangeListener(Runnable listener) {
        listeners.add(listener);
    }

    /** @return les clés d'une langue (sert aux tests : toutes les langues doivent avoir les mêmes) */
    Set<String> keys(String lang) {
        return bundles.get(lang).stringPropertyNames().stream().collect(Collectors.toSet());
    }

    private void fireChanged() {
        listeners.forEach(Runnable::run);
    }

    private static Properties load(String lang) {
        Properties properties = new Properties();
        String resource = "/i18n/messages_" + lang + ".properties";
        try (InputStream in = I18n.class.getResourceAsStream(resource)) {
            if (in == null) {
                System.err.println("I18n: fichier introuvable " + resource);
                return properties;
            }
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("I18n: fichier illisible " + resource + " : " + e);
        }
        return properties;
    }
}