package com.tawkit.a.ui;

import com.tawkit.a.model.DayTimes;
import com.tawkit.a.model.Prayer;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Tableau des prières : une colonne par prière, la prochaine est mise en valeur.
 * Toutes les méthodes doivent être appelées dans le thread Swing (EDT).
 */
public class PrayerTablePanel extends JPanel {

    private final Function<String, String> translate;
    private DayTimes day;
    private Prayer next;
    private Color accent = new Color(0xE0A800);

    public PrayerTablePanel(Function<String, String> translate) {
        this.translate = translate;
        setOpaque(false);
        setLayout(new GridLayout(1, 0, 8, 0));
    }

    /** Affiche les horaires d'un jour. */
    public void show(DayTimes day) {
        this.day = day;
        render();
    }

    /** Surligne une prière (null pour n'en surligner aucune). */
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
                add(createCell(row));
            }
        }
        revalidate();
        repaint();
    }

    private JPanel createCell(PrayerRow row) {
        JPanel cell = new JPanel(new GridLayout(2, 1));
        cell.setOpaque(false);
        cell.setBorder(row.highlighted()
                ? BorderFactory.createLineBorder(accent, 4)
                : BorderFactory.createLineBorder(Color.GRAY, 1));

        JLabel name = new JLabel(row.name(), SwingConstants.CENTER);
        name.setFont(name.getFont().deriveFont(row.highlighted() ? Font.BOLD : Font.PLAIN, 28f));

        JLabel time = new JLabel(row.time(), SwingConstants.CENTER);
        time.setFont(time.getFont().deriveFont(Font.BOLD, 44f));

        cell.add(name);
        cell.add(time);
        return cell;
    }
}