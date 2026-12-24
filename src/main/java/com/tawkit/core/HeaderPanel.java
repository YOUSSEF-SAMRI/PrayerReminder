package com.tawkit.core;

import com.tawkit.b.ui.ArabicFonts;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.time.Clock;

/**
 * En-tête d'affichage (tâche C6) : nom de la mosquée, horloge, date grégorienne et date hijri.
 *
 * <p>Le panneau ne garde aucune heure en mémoire : toutes les 250 ms, il demande à
 * {@link HeaderInfo} ce qu'il faut afficher d'après l'heure réelle. Il ne peut donc pas
 * dériver, même après plusieurs jours de fonctionnement.
 *
 * <p>L'heure vient de {@link AppClock} (heure légale du Maroc) et non du fuseau du
 * système : le réglage de Windows n'a pas d'influence.
 */
public class HeaderPanel extends JPanel {

    /** Intervalle de rafraîchissement, en millisecondes. */
    private static final int REFRESH_MS = 250;

    private final ConfigService config;
    private final Clock clock;

    private final JLabel name = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel time = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel gregorian = dateLabel();
    private final JLabel hijri = dateLabel();
    private final Timer timer = new Timer(REFRESH_MS, e -> refresh());

    /** Dernier contenu affiché ; sert à ne rien redessiner quand rien n'a changé. */
    private HeaderInfo shown;

    /** Crée l'en-tête avec l'horloge officielle de l'application. */
    public HeaderPanel(ConfigService config) {
        this(config, AppClock.system());
    }

    /** Constructeur pour les tests : permet d'injecter une horloge figée. */
    HeaderPanel(ConfigService config, Clock clock) {
        this.config = config;
        this.clock = clock;

        name.setFont(name.getFont().deriveFont(Font.BOLD, 28f));
        time.setFont(time.getFont().deriveFont(Font.BOLD, 64f));
        Font dateFont = ArabicFonts.resolve(ArabicFonts.BUNDLED_NAME).deriveFont(Font.BOLD, 28f);
        gregorian.setFont(dateFont);
        hijri.setFont(dateFont);

        JPanel dates = new JPanel(new GridLayout(1, 2));
        dates.setOpaque(false);
        dates.add(gregorian);
        dates.add(hijri);

        setLayout(new BorderLayout(0, 4));
        setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        add(name, BorderLayout.NORTH);
        add(time, BorderLayout.CENTER);
        add(dates, BorderLayout.SOUTH);
    }

    /** Une date posée sur une pastille arrondie, à la largeur du texte. */
    private static JLabel dateLabel() {
        return new JLabel(" ", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                int width = Math.min(getWidth(), getPreferredSize().width + 48);
                Cards.paint(g, getForeground(), (getWidth() - width) / 2, 0, width, getHeight(), 32);
                super.paintComponent(g);
            }
        };
    }

    /** Le composant « nom de la mosquée » : on y branche le double-clic vers l'admin. */
    public JLabel getNameLabel() {
        return name;
    }

    /** Se met à jour tout de suite, puis chaque 250 ms, tant que le panneau est dans une fenêtre. */
    @Override
    public void addNotify() {
        super.addNotify();
        refresh();
        timer.start();
    }

    /** Arrête le minuteur quand le panneau quitte la fenêtre (rien ne tourne pour rien). */
    @Override
    public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }

    private void refresh() {
        HeaderInfo info = HeaderInfo.compute(config, clock);
        if (info.equals(shown)) {
            return;
        }
        shown = info;
        name.setText(info.mosqueName());
        time.setText(info.time());
        gregorian.setText(info.gregorianDate());
        hijri.setText(info.hijriDate());
    }
}