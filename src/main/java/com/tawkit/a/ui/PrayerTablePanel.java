package com.tawkit.a.ui;

import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Prayer;
import java.awt.Color;
import java.awt.GridLayout;
import java.util.function.Function;
import javax.swing.JPanel;

/**
 * Tableau des prières : une carte par prière, la prochaine est remplie de la couleur
 * d'accent. Toutes les méthodes doivent être appelées dans le thread Swing (EDT).
 */
public class PrayerTablePanel extends JPanel {

    private static final int GAP = 12;

    private final Function<String, String> translate;
    private DayTimes day;
    private Prayer next;
    private Color accent = new Color(0xE0A800);

    public PrayerTablePanel(Function<String, String> translate) {
        this.translate = translate;
        setOpaque(false);
        setLayout(new GridLayout(1, 0, GAP, 0));
    }

    /** Affiche les horaires d'un jour. */
    public void show(DayTimes day) {
        this.day = day;
        render();
    }

    /** Met une prière en valeur (null pour n'en mettre aucune). */
    public void highlight(Prayer next) {
        this.next = next;
        render();
    }

    /** Couleur de la mise en valeur (fournie par le thème). */
    public void setAccent(Color accent) {
        this.accent = accent;
        render();
    }

    /** À appeler quand la langue change : retraduit les noms. */
    public void refresh() {
        render();
    }

    private void render() {
        removeAll();
        if (day != null) {
            for (PrayerRow row : PrayerTableModel.build(day, next, translate)) {
                PrayerCard card = new PrayerCard();
                card.set(row.name(), row.time(), row.highlighted(), accent);
                add(card);
            }
        }
        revalidate();
        repaint();
    }
}