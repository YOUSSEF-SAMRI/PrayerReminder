package com.tawkit.core;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Onglet « Général » de la fenêtre admin (tâche C5) : nom de la mosquée, décalage
 * d'horloge, langue, thème, volume et correction de la date hijri (C6).
 * Clés : {@code c.mosque.name}, {@code c.clock.offsetMin}, {@code c.lang},
 * {@code c.theme}, {@code c.volume} et {@code c.hijri.offset}.
 *
 * <p>La liste des thèmes vient de {@link Themes} (C7). Les textes viennent de {@link I18n}
 * (C10) : les libellés sont réécrits à chaque {@link #load}, donc à chaque ouverture de
 * l'admin. Les listes déroulantes enregistrent un code ({@code ar}, {@code dark}) mais
 * affichent son nom traduit.
 */
public class GeneralTab implements AdminTab {

    static final String KEY_NAME = "c.mosque.name";
    static final String KEY_OFFSET = "c.clock.offsetMin";
    static final String KEY_LANG = "c.lang";
    static final String KEY_THEME = "c.theme";
    static final String KEY_VOLUME = "c.volume";

    static final String DEFAULT_NAME = "Mosquée";
    static final int DEFAULT_OFFSET = 0;
    static final String DEFAULT_LANG = "fr";
    static final String DEFAULT_THEME = "dark";
    static final int DEFAULT_VOLUME = 80;

    /** Décalage d'horloge permis, en minutes. */
    static final int MAX_OFFSET = 120;

    private final I18n i18n;

    private final JLabel nameLabel = new JLabel();
    private final JLabel offsetLabel = new JLabel();
    private final JLabel langLabel = new JLabel();
    private final JLabel themeLabel = new JLabel();
    private final JLabel volumeLabel = new JLabel();
    private final JLabel hijriLabel = new JLabel();

    private final JTextField name = new JTextField(24);
    private final JSpinner offset = new JSpinner(new SpinnerNumberModel(0, -MAX_OFFSET, MAX_OFFSET, 1));
    private final JComboBox<String> lang = new JComboBox<>(I18n.LANGUAGES.toArray(new String[0]));
    private final JComboBox<String> theme = new JComboBox<>(Themes.names().toArray(new String[0]));
    private final JSlider volume = new JSlider(0, 100, DEFAULT_VOLUME);
    private final JSpinner hijriOffset = new JSpinner(
            new SpinnerNumberModel(0, -HijriCalendar.MAX_OFFSET, HijriCalendar.MAX_OFFSET, 1));
    // Doit rester après tous les composants : buildPanel() les utilise.
    private final JPanel panel = buildPanel();

    public GeneralTab(I18n i18n) {
        this.i18n = i18n;
        lang.setRenderer(new TranslatedRenderer("lang."));
        theme.setRenderer(new TranslatedRenderer("theme."));
        applyTexts();
    }

    @Override
    public String getTitle() {
        return i18n.t("general.title");
    }

    @Override
    public JComponent getComponent() {
        return panel;
    }

    @Override
    public void load(ConfigService config) {
        applyTexts();
        name.setText(config.get(KEY_NAME, DEFAULT_NAME));
        offset.setValue(clamp(config.getInt(KEY_OFFSET, DEFAULT_OFFSET), -MAX_OFFSET, MAX_OFFSET));
        lang.setSelectedItem(config.get(KEY_LANG, DEFAULT_LANG));
        theme.setSelectedItem(config.get(KEY_THEME, DEFAULT_THEME));
        volume.setValue(clamp(config.getInt(KEY_VOLUME, DEFAULT_VOLUME), 0, 100));
        hijriOffset.setValue(clamp(config.getInt(HeaderInfo.KEY_HIJRI_OFFSET, 0),
                -HijriCalendar.MAX_OFFSET, HijriCalendar.MAX_OFFSET));
    }

    @Override
    public Map<String, String> getValues() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put(KEY_NAME, name.getText().trim());
        values.put(KEY_OFFSET, String.valueOf(offset.getValue()));
        values.put(KEY_LANG, String.valueOf(lang.getSelectedItem()));
        values.put(KEY_THEME, String.valueOf(theme.getSelectedItem()));
        values.put(KEY_VOLUME, String.valueOf(volume.getValue()));
        values.put(HeaderInfo.KEY_HIJRI_OFFSET, String.valueOf(hijriOffset.getValue()));
        return values;
    }

    @Override
    public String validate() {
        if (name.getText().isBlank()) {
            return i18n.t("general.nameEmpty");
        }
        return null;
    }

    /** Réécrit tous les libellés dans la langue active. */
    private void applyTexts() {
        nameLabel.setText(i18n.t("general.name"));
        offsetLabel.setText(i18n.t("general.offset"));
        langLabel.setText(i18n.t("general.lang"));
        themeLabel.setText(i18n.t("general.theme"));
        volumeLabel.setText(i18n.t("general.volume"));
        hijriLabel.setText(i18n.t("general.hijri"));
    }

    private JPanel buildPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 8, 6, 8);
        c.anchor = GridBagConstraints.WEST;
        addRow(p, c, 0, nameLabel, name);
        addRow(p, c, 1, offsetLabel, offset);
        addRow(p, c, 2, langLabel, lang);
        addRow(p, c, 3, themeLabel, theme);
        addRow(p, c, 4, volumeLabel, volume);
        addRow(p, c, 5, hijriLabel, hijriOffset);
        // Pousse tout vers le haut.
        c.gridx = 0; c.gridy = 6; c.weighty = 1;
        p.add(new JLabel(), c);
        return p;
    }

    private static void addRow(JPanel p, GridBagConstraints c, int row, JLabel label, JComponent field) {
        c.gridy = row;
        c.gridx = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        p.add(label, c);
        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        p.add(field, c);
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    /** Affiche le nom traduit d'un code (« dark » devient « Sombre ») sans changer la valeur. */
    private final class TranslatedRenderer extends DefaultListCellRenderer {

        private final String prefix;

        TranslatedRenderer(String prefix) {
            this.prefix = prefix;
        }

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            String text = value == null ? "" : i18n.t(prefix + value);
            return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
        }
    }
}