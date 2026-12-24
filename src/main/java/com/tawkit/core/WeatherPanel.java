package com.tawkit.core;

import com.tawkit.b.ui.ArabicFonts;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Bandeau météo sur 7 jours (tâche C9) : pour chaque jour, son nom, le ciel et les
 * températures maximale et minimale.
 *
 * <p>Le panneau se cache tout seul quand il n'y a aucune donnée (ni Internet, ni cache) :
 * l'écran ne montre alors aucune erreur. Les jours déjà passés sont ignorés, et un minuteur
 * vérifie chaque minute que « aujourd'hui » est toujours le bon jour. Les textes suivent la
 * langue choisie ({@link I18n}).
 */
public class WeatherPanel extends JPanel {

    /** Nombre de jours affichés. */
    static final int DAYS = 7;

    /** Intervalle de vérification du jour, en millisecondes. */
    private static final int REFRESH_MS = 60_000;

    private final WeatherService service;
    private final I18n i18n;
    private final Clock clock;

    private final JLabel[] dayLabels = new JLabel[DAYS];
    private final JLabel[] skyLabels = new JLabel[DAYS];
    private final JLabel[] tempLabels = new JLabel[DAYS];
    private final Timer timer = new Timer(REFRESH_MS, e -> refresh());

    /** Crée le panneau avec l'horloge officielle de l'application. */
    public WeatherPanel(WeatherService service, I18n i18n) {
        this(service, i18n, AppClock.system());
    }

    /** Constructeur pour les tests : permet d'injecter une horloge figée. */
    WeatherPanel(WeatherService service, I18n i18n, Clock clock) {
        super(new GridLayout(1, DAYS, 10, 0));
        this.service = service;
        this.i18n = i18n;
        this.clock = clock;

        for (int i = 0; i < DAYS; i++) {
            dayLabels[i] = label(Font.BOLD, 20f);
            skyLabels[i] = label(Font.PLAIN, 18f);
            tempLabels[i] = label(Font.BOLD, 22f);
            JPanel cell = card(i == 0 ? 60 : 28);   // la première carte ressort un peu plus
            cell.add(dayLabels[i]);
            cell.add(skyLabels[i]);
            cell.add(tempLabels[i]);
            add(cell);
        }
        setBorder(BorderFactory.createEmptyBorder(4, 16, 4, 16));

        // Les mises à jour arrivent d'un autre thread : on repasse par Swing.
        service.addChangeListener(() -> SwingUtilities.invokeLater(this::refresh));
        i18n.addChangeListener(this::refresh);
        refresh();
    }

    private static JPanel card(int alpha) {
        return new JPanel(new GridLayout(3, 1)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Cards.paint(g, getForeground(), 0, 0, getWidth(), getHeight(), alpha);
            }
        };
    }

    private static JLabel label(int style, float size) {
        JLabel label = new JLabel(" ", SwingConstants.CENTER);
        label.setFont(ArabicFonts.resolve(ArabicFonts.BUNDLED_NAME).deriveFont(style, size));
        return label;
    }

    /** Démarre la vérification du jour quand le panneau entre dans une fenêtre. */
    @Override
    public void addNotify() {
        super.addNotify();
        refresh();
        timer.start();
    }

    /** Arrête le minuteur quand le panneau quitte la fenêtre. */
    @Override
    public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }

    /** Réécrit les 7 colonnes d'après la prévision actuelle. À appeler depuis le thread Swing. */
    void refresh() {
        LocalDate today = LocalDate.now(clock);
        Locale locale = Locale.forLanguageTag(i18n.lang());
        List<WeatherDay> upcoming = service.current().days().stream()
                .filter(d -> !d.date().isBefore(today))      // les jours passés ne s'affichent plus
                .limit(DAYS)
                .toList();

        for (int i = 0; i < DAYS; i++) {
            if (i < upcoming.size()) {
                WeatherDay d = upcoming.get(i);
                dayLabels[i].setText(d.date().equals(today)
                        ? i18n.t("weather.today")
                        : d.date().format(DateTimeFormatter.ofPattern("EEE", locale)));
                skyLabels[i].setText(i18n.t(WeatherCodes.key(d.code())));
                tempLabels[i].setText(Math.round(d.max()) + "° / " + Math.round(d.min()) + "°");
            } else {
                dayLabels[i].setText(" ");
                skyLabels[i].setText(" ");
                tempLabels[i].setText(" ");
            }
        }
        setVisible(!upcoming.isEmpty());                      // aucune donnée : aucun message
        revalidate();
        repaint();
    }

    String dayText(int i) {
        return dayLabels[i].getText();
    }

    String skyText(int i) {
        return skyLabels[i].getText();
    }

    String tempText(int i) {
        return tempLabels[i].getText();
    }
}