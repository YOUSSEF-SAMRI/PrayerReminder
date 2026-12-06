package com.tawkit.core;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Panneau de fond de la fenêtre principale (tâche C7) : couleur du thème, ou image de fond
 * recouverte d'un voile de la couleur du thème pour que le texte reste lisible.
 *
 * <p>L'image est agrandie pour couvrir tout le panneau (elle peut être rognée sur les bords,
 * mais n'est jamais déformée).
 */
public class BackgroundPanel extends JPanel {

    /** Opacité du voile posé sur l'image, de 0 (aucun) à 255 (l'image disparaît). */
    static final int VEIL_ALPHA = 150;

    private BufferedImage image;

    public BackgroundPanel(LayoutManager layout) {
        super(layout);
    }

    /** @param image image de fond, ou {@code null} pour revenir à la couleur du thème */
    public void setImage(BufferedImage image) {
        this.image = image;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            int w = getWidth();
            int h = getHeight();
            Color bg = getBackground();
            g2.setColor(bg);
            g2.fillRect(0, 0, w, h);
            if (image != null) {
                double scale = Math.max((double) w / image.getWidth(), (double) h / image.getHeight());
                int dw = (int) Math.ceil(image.getWidth() * scale);
                int dh = (int) Math.ceil(image.getHeight() * scale);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.drawImage(image, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
                g2.setColor(new Color(bg.getRed(), bg.getGreen(), bg.getBlue(), VEIL_ALPHA));
                g2.fillRect(0, 0, w, h);
            }
        } finally {
            g2.dispose();
        }
    }
}