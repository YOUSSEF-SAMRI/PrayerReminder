package com.tawkit.a.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;

/**
 * Carte principale : « Prochaine prière : Fajr » et le compte à rebours en très grand.
 * Les polices suivent la hauteur de la carte. Appeler update() dans le thread Swing.
 */
public class CountdownPanel extends JComponent {

    private static final Color PLATE = new Color(0, 0, 0, 125);
    private static final Color EDGE = new Color(255, 255, 255, 70);

    private String title = "";
    private String time = "--:--:--";
    private Color accent = new Color(0xE0A800);

    public CountdownPanel() {
        setOpaque(false);
    }

    public void update(String titleText, String countdownText) {
        if (title.equals(titleText) && time.equals(countdownText)) {
            return;                                     // rien n'a changé : pas de repeinture
        }
        this.title = titleText;
        this.time = countdownText;
        repaint();
    }

    /** Couleur du trait sous le titre (fournie par le thème). */
    public void setAccent(Color accent) {
        this.accent = accent;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int arc = Math.max(20, h / 6);
            RoundRectangle2D shape = new RoundRectangle2D.Float(2, 2, w - 5, h - 5, arc, arc);
            g.setColor(PLATE);
            g.fill(shape);
            g.setColor(EDGE);
            g.draw(shape);

            Color text = getForeground() != null ? getForeground() : Color.WHITE;
            g.setColor(text);
            drawCentered(g, title, h * 0.14f, Font.PLAIN, w, (int) (h * 0.30));

            int barWidth = Math.max(60, w / 12);
            int barHeight = Math.max(4, h / 60);
            g.setColor(accent);
            g.fillRoundRect((w - barWidth) / 2, (int) (h * 0.37), barWidth, barHeight, barHeight, barHeight);

            g.setColor(text);
            drawCentered(g, time, h * 0.40f, Font.BOLD, w, (int) (h * 0.82));
        } finally {
            g.dispose();
        }
    }

    private void drawCentered(Graphics2D g, String text, float size, int style, int width, int baseline) {
        Font font = getFont().deriveFont(style, size);
        FontMetrics fm = g.getFontMetrics(font);
        int max = (int) (width * 0.9);
        while (fm.stringWidth(text) > max && font.getSize2D() > 8) {
            font = font.deriveFont(font.getSize2D() - 1);
            fm = g.getFontMetrics(font);
        }
        g.setFont(font);
        g.drawString(text, (width - fm.stringWidth(text)) / 2, baseline);
    }
}