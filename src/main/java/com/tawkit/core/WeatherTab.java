package com.tawkit.core;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Onglet « Météo » de la fenêtre admin (tâche C9) : lieu des prévisions, en latitude et
 * longitude. Clés : {@code c.weather.lat} et {@code c.weather.lon}.
 *
 * <p>L'enregistrement est refusé si une valeur n'est pas un nombre (avec un point décimal,
 * pas une virgule) ou sort des limites (latitude de -90 à 90, longitude de -180 à 180).
 * Les textes viennent de {@link I18n} (C10).
 */
public class WeatherTab implements AdminTab {

    private final I18n i18n;
    private final JLabel latLabel = new JLabel();
    private final JLabel lonLabel = new JLabel();
    private final JLabel hint = new JLabel();
    private final JTextField lat = new JTextField(14);
    private final JTextField lon = new JTextField(14);
    private final JPanel panel = buildPanel();

    public WeatherTab(I18n i18n) {
        this.i18n = i18n;
        applyTexts();
    }

    @Override
    public String getTitle() {
        return i18n.t("weathertab.title");
    }

    @Override
    public JComponent getComponent() {
        return panel;
    }

    @Override
    public void load(ConfigService config) {
        applyTexts();
        lat.setText(config.get(WeatherService.KEY_LAT, String.valueOf(WeatherService.DEFAULT_LAT)));
        lon.setText(config.get(WeatherService.KEY_LON, String.valueOf(WeatherService.DEFAULT_LON)));
    }

    @Override
    public Map<String, String> getValues() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put(WeatherService.KEY_LAT, lat.getText().trim());
        values.put(WeatherService.KEY_LON, lon.getText().trim());
        return values;
    }

    @Override
    public String validate() {
        String error = check(lat, "weathertab.lat", 90);
        return error != null ? error : check(lon, "weathertab.lon", 180);
    }

    /** @return un message d'erreur dans la langue active, ou {@code null} si la valeur est bonne */
    private String check(JTextField field, String labelKey, int limit) {
        String name = i18n.t(labelKey);
        double value;
        try {
            value = Double.parseDouble(field.getText().trim());
        } catch (NumberFormatException e) {
            return i18n.t("weathertab.invalid", name);
        }
        if (!Double.isFinite(value)) {
            return i18n.t("weathertab.invalid", name);
        }
        if (Math.abs(value) > limit) {
            return i18n.t("weathertab.range", name, limit);
        }
        return null;
    }

    /** Réécrit tous les libellés dans la langue active. */
    private void applyTexts() {
        latLabel.setText(i18n.t("weathertab.lat"));
        lonLabel.setText(i18n.t("weathertab.lon"));
        hint.setText(i18n.t("weathertab.hint"));
    }

    private JPanel buildPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 8, 6, 8);
        c.anchor = GridBagConstraints.WEST;

        c.gridy = 0;
        c.gridx = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        p.add(latLabel, c);
        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        p.add(lat, c);

        c.gridy = 1;
        c.gridx = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        p.add(lonLabel, c);
        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        p.add(lon, c);

        c.gridy = 2;
        c.gridx = 0; c.gridwidth = 2; c.fill = GridBagConstraints.NONE;
        p.add(hint, c);
        c.gridwidth = 1;

        // Pousse tout vers le haut.
        c.gridx = 0; c.gridy = 3; c.weighty = 1;
        p.add(new JLabel(), c);
        return p;
    }
}