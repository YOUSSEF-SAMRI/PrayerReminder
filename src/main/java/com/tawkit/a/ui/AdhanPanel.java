package com.tawkit.a.ui;

import com.tawkit.core.BackgroundImage;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Écran affiché pendant l'adhan : titre, nom de la prière, message, sur fond personnalisé. */
public class AdhanPanel extends JPanel {

    private static final int VEIL_ALPHA = 110;

    private final JLabel title = new JLabel("", SwingConstants.CENTER);
    private final JLabel prayer = new JLabel("", SwingConstants.CENTER);
    private final JLabel message = new JLabel("", SwingConstants.CENTER);
    private BufferedImage image;
    private String imagePath = "";

    public AdhanPanel() {
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        setLayout(new GridLayout(3, 1, 0, 16));
        style(title, Font.PLAIN, 56f);
        style(prayer, Font.BOLD, 130f);
        style(message, Font.PLAIN, 44f);
        add(title);
        add(prayer);
        add(message);
    }

    public void showAdhan(AdhanStyle style, String titleText, String prayerName, String messageText) {
        setBackground(style.background());
        for (JLabel label : new JLabel[] {title, prayer, message}) {
            label.setForeground(style.foreground());
        }
        if (!imagePath.equals(style.image())) {          // on ne relit le fichier que s'il change
            imagePath = style.image();
            image = BackgroundImage.load(imagePath);
        }
        title.setText(titleText);
        prayer.setText(prayerName);
        String safe = messageText.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        message.setText("<html><div style='text-align:center'>" + safe + "</div></html>");
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (image == null) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            double scale = Math.max((double) getWidth() / image.getWidth(),
                    (double) getHeight() / image.getHeight());
            int w = (int) Math.ceil(image.getWidth() * scale);
            int h = (int) Math.ceil(image.getHeight() * scale);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(image, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, null);
            Color bg = getBackground();                  // voile pour garder le texte lisible
            g2.setColor(new Color(bg.getRed(), bg.getGreen(), bg.getBlue(), VEIL_ALPHA));
            g2.fillRect(0, 0, getWidth(), getHeight());
        } finally {
            g2.dispose();
        }
    }

    private static void style(JLabel label, int fontStyle, float size) {
        label.setFont(label.getFont().deriveFont(fontStyle, size));
    }
}