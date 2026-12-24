package com.tawkit.a.ui;

import com.tawkit.a.config.AConfig;
import com.tawkit.a.model.Prayer;
import com.tawkit.a.provider.AdhanLibCalculator;
import com.tawkit.a.provider.AdjustedTimesProvider;
import com.tawkit.a.provider.PrayerTimesFactory;
import com.tawkit.a.provider.PrayerTimesProvider;
import com.tawkit.core.AdminTab;
import com.tawkit.core.AppClock;
import com.tawkit.core.ConfigService;
import com.tawkit.core.I18n;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.TitledBorder;

/**
 * Onglet « Horaires » de la fenêtre admin (tâche A12) : tout le module A se règle ici.
 * Clés : a.mode, a.lat, a.lon, a.method, a.time.*, a.adjust.*, a.fixed.*, a.iqama.*,
 * a.before.minutes, a.iqama.message(.sec), a.blackout.minutes, a.jumua.*.
 *
 * <p>{@link #validate()} construit la même chaîne de fournisseurs que l'application
 * ({@link PrayerTimesFactory}) avec les valeurs saisies : si elle accepte, l'enregistrement
 * ne peut pas casser l'écran.
 */
public class HorairesTab implements AdminTab {

    private static final String TIME_PREFIX = "a.time.";
    private static final Prayer[] PRAYERS = Prayer.dailyPrayers();
    private static final int MAX_ADJUST = AdjustedTimesProvider.MAX_ADJUST_MINUTES;

    private final I18n i18n;

    private final Map<JLabel, String> labelKeys = new LinkedHashMap<>();
    private final Map<TitledBorder, String> borderKeys = new LinkedHashMap<>();
    private final Map<Prayer, JLabel> prayerLabels = new EnumMap<>(Prayer.class);

    private final JComboBox<String> mode = new JComboBox<>(new String[] {"manual", "auto"});
    private final JTextField lat = new JTextField(10);
    private final JTextField lon = new JTextField(10);
    private final JComboBox<String> method =
            new JComboBox<>(AdhanLibCalculator.METHODS.toArray(new String[0]));

    private final Map<Prayer, JTextField> time = new EnumMap<>(Prayer.class);
    private final Map<Prayer, JSpinner> adjust = new EnumMap<>(Prayer.class);
    private final Map<Prayer, JTextField> fixed = new EnumMap<>(Prayer.class);
    private final Map<Prayer, JSpinner> iqama = new EnumMap<>(Prayer.class);

    private final JSpinner before = spinner(AConfig.DEFAULT_BEFORE_MINUTES, 0, 120);
    private final JTextField iqamaMessage = new JTextField(30);
    private final JSpinner messageSec = spinner(AConfig.DEFAULT_IQAMA_MESSAGE_SEC, 5, 300);
    private final JSpinner blackout = spinner(AConfig.DEFAULT_BLACKOUT_MINUTES, 0, 60);

    private final JTextField jumuaTime = new JTextField(6);
    private final JSpinner jumuaDelay = spinner(AConfig.DEFAULT_JUMUA_DELAY, 0, 120);
    private final JTextField jumuaMessage = new JTextField(30);

    private final JComponent component;

    public HorairesTab(I18n i18n) {
        this.i18n = i18n;
        for (Prayer p : PRAYERS) {
            prayerLabels.put(p, new JLabel());
            time.put(p, new JTextField(6));
            adjust.put(p, spinner(0, -MAX_ADJUST, MAX_ADJUST));
            fixed.put(p, new JTextField(6));
            if (p.hasAdhan()) {
                iqama.put(p, spinner(AConfig.defaultIqama(p), 0, 120));
            }
        }
        mode.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                String text = value == null ? "" : i18n.t("a.tab.mode." + value);
                return super.getListCellRendererComponent(list, text, index, selected, focus);
            }
        });
        this.component = new JScrollPane(build());
        applyTexts();
    }

    @Override
    public String getTitle() {
        return i18n.t("a.tab.title");
    }

    @Override
    public JComponent getComponent() {
        return component;
    }

    @Override
    public void load(ConfigService config) {
        applyTexts();
        Function<String, String> read = key -> config.get(key, "");

        mode.setSelectedItem(AConfig.isAuto(read) ? "auto" : "manual");
        lat.setText(config.get(AConfig.KEY_LAT, String.valueOf(AConfig.DEFAULT_LAT)));
        lon.setText(config.get(AConfig.KEY_LON, String.valueOf(AConfig.DEFAULT_LON)));
        String m = config.get(AConfig.KEY_METHOD, AConfig.DEFAULT_METHOD).trim().toUpperCase(Locale.ROOT);
        method.setSelectedItem(AdhanLibCalculator.METHODS.contains(m) ? m : AConfig.DEFAULT_METHOD);

        for (Prayer p : PRAYERS) {
            time.get(p).setText(config.get(TIME_PREFIX + p.name(), ""));
            adjust.get(p).setValue(clamp(config.getInt(AdjustedTimesProvider.ADJUST_PREFIX + p.name(), 0),
                    -MAX_ADJUST, MAX_ADJUST));
            fixed.get(p).setText(config.get(AdjustedTimesProvider.FIXED_PREFIX + p.name(), ""));
            if (p.hasAdhan()) {
                iqama.get(p).setValue(AConfig.iqamaDelay(p, read));
            }
        }

        before.setValue(AConfig.beforeMinutes(read));
        iqamaMessage.setText(config.get(AConfig.KEY_IQAMA_MESSAGE, ""));
        messageSec.setValue(AConfig.iqamaMessageSeconds(read));
        blackout.setValue(AConfig.blackoutMinutes(read));

        jumuaTime.setText(config.get(AConfig.KEY_JUMUA_TIME, ""));
        jumuaDelay.setValue(AConfig.iqamaDelay(Prayer.JUMUA, read));
        jumuaMessage.setText(config.get(AConfig.KEY_JUMUA_MESSAGE, ""));
    }

    @Override
    public Map<String, String> getValues() {
        Map<String, String> v = new LinkedHashMap<>();
        v.put(AConfig.KEY_MODE, String.valueOf(mode.getSelectedItem()));
        v.put(AConfig.KEY_LAT, lat.getText().trim());
        v.put(AConfig.KEY_LON, lon.getText().trim());
        v.put(AConfig.KEY_METHOD, String.valueOf(method.getSelectedItem()));

        for (Prayer p : PRAYERS) {
            v.put(TIME_PREFIX + p.name(), time.get(p).getText().trim());
        }
        for (Prayer p : PRAYERS) {
            v.put(AdjustedTimesProvider.ADJUST_PREFIX + p.name(), String.valueOf(intOf(adjust.get(p))));
        }
        for (Prayer p : PRAYERS) {
            v.put(AdjustedTimesProvider.FIXED_PREFIX + p.name(), fixed.get(p).getText().trim());
        }
        for (Prayer p : PRAYERS) {
            if (p.hasAdhan()) {
                v.put(AConfig.KEY_IQAMA_PREFIX + p.name(), String.valueOf(intOf(iqama.get(p))));
            }
        }

        v.put(AConfig.KEY_BEFORE_MINUTES, String.valueOf(intOf(before)));
        v.put(AConfig.KEY_IQAMA_MESSAGE, iqamaMessage.getText().trim());
        v.put(AConfig.KEY_IQAMA_MESSAGE_SEC, String.valueOf(intOf(messageSec)));
        v.put(AConfig.KEY_BLACKOUT_MINUTES, String.valueOf(intOf(blackout)));

        v.put(AConfig.KEY_JUMUA_TIME, jumuaTime.getText().trim());
        v.put(AConfig.KEY_JUMUA_DELAY, String.valueOf(intOf(jumuaDelay)));
        v.put(AConfig.KEY_JUMUA_MESSAGE, jumuaMessage.getText().trim());
        return v;
    }

    @Override
    public String validate() {
        Map<String, String> v = getValues();

        String error = checkNumber(AConfig.KEY_LAT, v.get(AConfig.KEY_LAT), -90, 90);
        if (error == null) {
            error = checkNumber(AConfig.KEY_LON, v.get(AConfig.KEY_LON), -180, 180);
        }
        if (error != null) {
            return error;
        }

        // Même chaîne que l'application, avec les valeurs saisies : un jour normal et le
        // prochain vendredi (pour la prière du vendredi).
        try {
            PrayerTimesProvider provider = PrayerTimesFactory.create(v::get);
            LocalDate today = LocalDate.now(AppClock.ZONE);
            provider.timesFor(today);
            provider.timesFor(today.with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY)));
        } catch (IllegalStateException e) {
            return e.getMessage();
        }
        return null;
    }

    // ---------- construction de l'écran ----------

    private JComponent build() {
        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.add(section("a.tab.section.source", sourcePanel()));
        root.add(section("a.tab.section.prayers", prayersPanel()));
        root.add(section("a.tab.section.jumua", jumuaPanel()));
        root.add(section("a.tab.section.screens", screensPanel()));
        return root;
    }

    private JPanel sourcePanel() {
        JPanel p = new JPanel(new GridBagLayout());
        addRow(p, 0, label("a.tab.mode"), mode);
        addRow(p, 1, label("a.tab.lat"), lat);
        addRow(p, 2, label("a.tab.lon"), lon);
        addRow(p, 3, label("a.tab.method"), method);
        return p;
    }

    private JPanel prayersPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.add(label("a.tab.col.time"), cell(1, 0));
        p.add(label("a.tab.col.adjust"), cell(2, 0));
        p.add(label("a.tab.col.fixed"), cell(3, 0));
        p.add(label("a.tab.col.iqama"), cell(4, 0));
        int row = 1;
        for (Prayer prayer : PRAYERS) {
            p.add(prayerLabels.get(prayer), cell(0, row));
            p.add(time.get(prayer), cell(1, row));
            p.add(adjust.get(prayer), cell(2, row));
            p.add(fixed.get(prayer), cell(3, row));
            if (prayer.hasAdhan()) {
                p.add(iqama.get(prayer), cell(4, row));
            }
            row++;
        }
        return p;
    }

    private JPanel jumuaPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        addRow(p, 0, label("a.tab.jumua.time"), jumuaTime);
        addRow(p, 1, label("a.tab.jumua.delay"), jumuaDelay);
        addRow(p, 2, label("a.tab.jumua.message"), jumuaMessage);
        return p;
    }

    private JPanel screensPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        addRow(p, 0, label("a.tab.before"), before);
        addRow(p, 1, label("a.tab.iqama.message"), iqamaMessage);
        addRow(p, 2, label("a.tab.iqama.message.sec"), messageSec);
        addRow(p, 3, label("a.tab.blackout"), blackout);
        return p;
    }

    private JPanel section(String titleKey, JPanel content) {
        TitledBorder border = BorderFactory.createTitledBorder("");
        borderKeys.put(border, titleKey);
        content.setBorder(border);
        content.setAlignmentX(Component.LEFT_ALIGNMENT);
        return content;
    }

    private JLabel label(String key) {
        JLabel label = new JLabel();
        labelKeys.put(label, key);
        return label;
    }

    /** Réécrit tous les libellés dans la langue active. */
    private void applyTexts() {
        labelKeys.forEach((label, key) -> label.setText(i18n.t(key)));
        borderKeys.forEach((border, key) -> border.setTitle(i18n.t(key)));
        prayerLabels.forEach((prayer, label) -> label.setText(i18n.t(prayer.i18nKey())));
        component.repaint();
    }

    private static void addRow(JPanel p, int row, JLabel label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 8, 4, 8);
        c.gridy = row;
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        p.add(label, c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        p.add(field, c);
    }

    private static GridBagConstraints cell(int x, int y) {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 8, 3, 8);
        c.gridx = x;
        c.gridy = y;
        c.anchor = GridBagConstraints.WEST;
        return c;
    }

    // ---------- petits outils ----------

    private static JSpinner spinner(int value, int min, int max) {
        return new JSpinner(new SpinnerNumberModel(value, min, max, 1));
    }

    private static int intOf(JSpinner spinner) {
        return ((Number) spinner.getValue()).intValue();
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    /** Vide = valeur par défaut (acceptée) ; sinon un nombre dans la plage, virgule permise. */
    private static String checkNumber(String key, String raw, double min, double max) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        double value;
        try {
            value = Double.parseDouble(raw.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return key + " : valeur invalide \"" + raw + "\"";
        }
        if (!Double.isFinite(value) || value < min || value > max) {
            return key + " : doit être entre " + min + " et " + max;
        }
        return null;
    }
}