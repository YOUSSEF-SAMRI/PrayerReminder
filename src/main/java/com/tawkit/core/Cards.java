package com.tawkit.core;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Fond arrondi et translucide, teinté avec la couleur du texte du thème. */
final class Cards {

    private Cards() {
    }

    /** @param alpha opacité de 0 (invisible) à 255 */
    static void paint(Graphics graphics, Color tint, int x, int y, int width, int height, int alpha) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), alpha));
        g.fillRoundRect(x, y, width, height, 24, 24);
        g.dispose();
    }
}