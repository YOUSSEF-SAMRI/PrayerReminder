package com.tawkit.core;

import org.junit.jupiter.api.Test;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class BackgroundPanelTest {

    private static final Color BG = new Color(0x1E1E1E);

    /** Dessine le panneau dans une image en mémoire (aucune fenêtre nécessaire). */
    private static int centerPixel(BackgroundPanel panel) {
        panel.setBackground(BG);
        panel.setSize(40, 40);
        BufferedImage out = new BufferedImage(40, 40, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        panel.paint(g);
        g.dispose();
        return out.getRGB(20, 20) & 0xFFFFFF;
    }

    @Test
    void withoutImageThePanelIsFilledWithTheThemeBackground() {
        assertEquals(BG.getRGB() & 0xFFFFFF, centerPixel(new BackgroundPanel(new BorderLayout())));
    }

    @Test
    void withAnImageTheImageShowsThroughTheVeil() {
        BufferedImage blue = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = blue.createGraphics();
        g.setColor(Color.BLUE);
        g.fillRect(0, 0, 10, 10);
        g.dispose();
        BackgroundPanel panel = new BackgroundPanel(new BorderLayout());
        panel.setImage(blue);

        int pixel = centerPixel(panel);

        assertNotEquals(BG.getRGB() & 0xFFFFFF, pixel, "l'image doit se voir");
        assertNotEquals(Color.BLUE.getRGB() & 0xFFFFFF, pixel, "le voile doit atténuer l'image");
    }
}