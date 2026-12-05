package com.tawkit.core;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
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
 * <p>La liste des thèmes vient de {@link Themes} (C7) : ajouter un thème là-bas suffit.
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

    private final JTextField name = new JTextField(24);
    private final JSpinner offset = new JSpinner(new SpinnerNumberModel(0, -MAX_OFFSET, MAX_OFFSET, 1));
    private final JComboBox<String> lang = new JComboBox<>(new String[]{"ar", "fr", "en"});
    private final JComboBox<String> theme = new JComboBox<>(Themes.names().toArray(new String[0]));
    private final JSlider volume = new JSlider(0, 100, DEFAULT_VOLUME);
    private final JSpinner hijriOffset = new JSpinner(
            new SpinnerNumberModel(0, -HijriCalendar.MAX_OFFSET, HijriCalendar.MAX_OFFSET, 1));
    // Doit rester après tous les composants : buildPanel() les utilise.
    private final JPanel panel = buildPanel();

    @Override
    public String getTitle() {
        return "Général";
    }

    @Override
    public JComponent getComponent() {
        return panel;
    }

    @Override
    public void load(ConfigService config) {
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
            return "Le nom de la mosquée ne peut pas être vide.";
        }
        return null;
    }

    private JPanel buildPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 8, 6, 8);
        c.anchor = GridBagConstraints.WEST;
        addRow(p, c, 0, "Nom de la mosquée", name);
        addRow(p, c, 1, "Décalage d'horloge (minutes)", offset);
        addRow(p, c, 2, "Langue", lang);
        addRow(p, c, 3, "Thème", theme);
        addRow(p, c, 4, "Volume", volume);
        addRow(p, c, 5, "Correction date hijri (jours)", hijriOffset);
        // Pousse tout vers le haut.
        c.gridx = 0; c.gridy = 6; c.weighty = 1;
        p.add(new JLabel(), c);
        return p;
    }

    private static void addRow(JPanel p, GridBagConstraints c, int row, String label, JComponent field) {
        c.gridy = row;
        c.gridx = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        p.add(new JLabel(label), c);
        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        p.add(field, c);
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}