package com.tawkit.a.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;

/**
 * Une carte du tableau : nom de la prière et heure, sur une plaque arrondie translucide.
 * Les polices sont calculées d'après la hauteur de la carte, donc l'affichage s'adapte
 * à la taille de la fenêtre. La prochaine prière est remplie de la couleur d'accent.
 */
final class PrayerCard extends JComponent {

    private static final Color PLATE = new Color(0, 0, 0, 125);     // fond : noir, ~50 % opaque
    private static final Color EDGE = new Color(255, 255, 255, 70);

    private String name = "";
    private String time = "--:--";
    private boolean highlighted;
    private Color accent = new Color(0xE0A800);

    PrayerCard() {
        setOpaque(false);
    }

    void set(String name, String time, boolean highlighted, Color accent) {
        this.name = name;
        this.time = time;
        this.highlighted = highlighted;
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
            int arc = Math.max(16, h / 5);
            RoundRectangle2D shape = new RoundRectangle2D.Float(2, 2, w - 5, h - 5, arc, arc);

            g.setColor(highlighted ? accent : PLATE);
            g.fill(shape);
            g.setStroke(new BasicStroke(highlighted ? 3f : 1.2f));
            g.setColor(highlighted ? accent.brighter() : EDGE);
            g.draw(shape);

            Color text = highlighted ? readableOn(accent)
                    : (getForeground() != null ? getForeground() : Color.WHITE);
            g.setColor(text);
            drawCentered(g, name, h * 0.17f, highlighted ? Font.BOLD : Font.PLAIN, w, (int) (h * 0.36));
            drawCentered(g, time, h * 0.34f, Font.BOLD, w, (int) (h * 0.80));
        } finally {
            g.dispose();
        }
    }

    /** Dessine le texte centré ; réduit la police si le texte dépasse la carte. */
    private void drawCentered(Graphics2D g, String text, float size, int style, int width, int baseline) {
        Font font = getFont().deriveFont(style, size);
        FontMetrics fm = g.getFontMetrics(font);
        int max = (int) (width * 0.88);
        while (fm.stringWidth(text) > max && font.getSize2D() > 8) {
            font = font.deriveFont(font.getSize2D() - 1);
            fm = g.getFontMetrics(font);
        }
        g.setFont(font);
        g.drawString(text, (width - fm.stringWidth(text)) / 2, baseline);
    }

    /** Noir ou blanc, selon la luminosité du fond : le texte reste lisible sur n'importe quel accent. */
    static Color readableOn(Color background) {
        double luminance = 0.299 * background.getRed() + 0.587 * background.getGreen()
                + 0.114 * background.getBlue();
        return luminance > 150 ? new Color(0x111111) : Color.WHITE;
    }
}