package com.tawkit.a.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Contenu du calque d'iqama : nom de la prière, puis compte à rebours ou message. */
public class IqamaPanel extends JPanel {

    private final JLabel prayer = new JLabel("", SwingConstants.CENTER);
    private final JLabel title = new JLabel("", SwingConstants.CENTER);
    private final JLabel main = new JLabel("", SwingConstants.CENTER);

    public IqamaPanel() {
        setBackground(new Color(0x101820));
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        setLayout(new GridLayout(3, 1, 0, 16));
        style(prayer, 96f, Font.BOLD);
        style(title, 40f, Font.PLAIN);
        style(main, 110f, Font.BOLD);
        add(prayer);
        add(title);
        add(main);
    }

    /** Attente de l'iqama : nom, titre, et temps restant. */
    public void showCountdown(String prayerName, String titleText, String remaining) {
        prayer.setText(prayerName);
        title.setText(titleText);
        main.setFont(main.getFont().deriveFont(Font.BOLD, 110f));
        main.setText(remaining);
    }

    /** L'heure de l'iqama : nom et message. */
    public void showMessage(String prayerName, String message) {
        prayer.setText(prayerName);
        title.setText("");
        main.setFont(main.getFont().deriveFont(Font.BOLD, 56f));
        main.setText("<html><div style='text-align:center'>" + escape(message) + "</div></html>");
    }

    private static void style(JLabel label, float size, int fontStyle) {
        label.setForeground(Color.WHITE);
        label.setFont(label.getFont().deriveFont(fontStyle, size));
    }

    /** Le message peut venir de l'admin : on neutralise le HTML. */
    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}