package com.tawkit.b.ui;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.text.AttributedCharacterIterator;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Bandeau de texte arabe : de droite à gauche, taille auto-ajustée, fondu entre deux textes. */
public class TextBanner extends JComponent {

    static final int MIN_SIZE = 14;
    static final int MAX_SIZE = 64;
    private static final int PADDING = 16;
    private static final int FADE_DELAY_MS = 30;
    private static final float FADE_STEP = 0.1f;

    private enum Phase { IDLE, FADING_OUT, FADING_IN }

    /** Résultat du calcul : la police retenue, les lignes et leur hauteur totale. */
    record Fitted(Font font, List<TextLayout> lines, float height) { }

    private Font baseFont = new Font(Font.DIALOG, Font.PLAIN, 12);
    private final Timer fadeTimer = new Timer(FADE_DELAY_MS, event -> fadeStep());

    private String text = "";
    private String pendingText = "";
    private float alpha = 1f;
    private Phase phase = Phase.IDLE;

    // Cache du dernier calcul de mise en page
    private Fitted fitted;
    private String fittedText;
    private int fittedWidth;
    private int fittedHeight;

    public TextBanner() {
        setOpaque(false);
    }
    /** Change la police du texte (à appeler dans le thread Swing). La taille est recalculée automatiquement. */
    public void setBaseFont(Font font) {
        this.baseFont = Objects.requireNonNull(font, "font obligatoire").deriveFont(Font.PLAIN, 12f);
        this.fittedText = null;            // force le recalcul de la mise en page
        repaint();
    }
    /** Affiche un texte (avec fondu). Peut être appelée depuis n'importe quel thread. */
    public void showText(String newText) {
        Objects.requireNonNull(newText, "newText obligatoire");
        if (SwingUtilities.isEventDispatchThread()) {
            startTransition(newText);
        } else {
            SwingUtilities.invokeLater(() -> startTransition(newText));
        }
    }

    private void startTransition(String newText) {
        if (text.isEmpty()) {              // tout premier texte : pas de fondu
            text = newText;
            alpha = 1f;
            repaint();
            return;
        }
        pendingText = newText;
        if (phase == Phase.IDLE) {
            phase = Phase.FADING_OUT;
            fadeTimer.start();
        } else if (phase == Phase.FADING_IN) {
            phase = Phase.FADING_OUT;      // on repart en sens inverse
        }
    }

    private void fadeStep() {
        if (phase == Phase.FADING_OUT) {
            alpha -= FADE_STEP;
            if (alpha <= 0f) {
                alpha = 0f;
                text = pendingText;
                phase = Phase.FADING_IN;
            }
        } else if (phase == Phase.FADING_IN) {
            alpha += FADE_STEP;
            if (alpha >= 1f) {
                alpha = 1f;
                phase = Phase.IDLE;
                fadeTimer.stop();
            }
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            refreshLayout(g2.getFontRenderContext());
            if (fitted == null || fitted.lines().isEmpty()) {
                return;
            }
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    Math.max(0f, Math.min(1f, alpha))));
            g2.setColor(getForeground());

            float y = (getHeight() - fitted.height()) / 2f;
            for (TextLayout line : fitted.lines()) {
                y += line.getAscent();
                float x = (getWidth() - line.getVisibleAdvance()) / 2f;
                line.draw(g2, x, y);
                y += line.getDescent() + line.getLeading();
            }
        } finally {
            g2.dispose();
        }
    }

    /** Recalcule les lignes seulement si le texte ou la taille du composant a changé. */
    private void refreshLayout(FontRenderContext frc) {
        int w = getWidth();
        int h = getHeight();
        if (text.equals(fittedText) && w == fittedWidth && h == fittedHeight) {
            return;
        }
        fitted = fit(text, baseFont, w - 2 * PADDING, h - 2 * PADDING, frc);
        fittedText = text;
        fittedWidth = w;
        fittedHeight = h;
    }

    /** Choisit la plus grande police dont les lignes tiennent dans width x height. */
    static Fitted fit(String text, Font base, float width, float height, FontRenderContext frc) {
        if (text.isEmpty()) {
            return new Fitted(base, List.of(), 0f);
        }
        float safeWidth = Math.max(1f, width);
        int size = FontFitter.largestFitting(MIN_SIZE, MAX_SIZE,
                s -> totalHeight(wrap(text, base.deriveFont((float) s), safeWidth, frc)) <= height);
        Font font = base.deriveFont((float) size);
        List<TextLayout> lines = wrap(text, font, safeWidth, frc);
        return new Fitted(font, lines, totalHeight(lines));
    }

    /** Coupe le texte en lignes de largeur maximale donnée (arabe : sens de lecture RTL). */
    private static List<TextLayout> wrap(String text, Font font, float width, FontRenderContext frc) {
        AttributedString attributed = new AttributedString(text);
        attributed.addAttribute(TextAttribute.FONT, font);
        attributed.addAttribute(TextAttribute.RUN_DIRECTION, TextAttribute.RUN_DIRECTION_RTL);
        AttributedCharacterIterator iterator = attributed.getIterator();
        LineBreakMeasurer measurer = new LineBreakMeasurer(iterator, frc);

        List<TextLayout> lines = new ArrayList<>();
        while (measurer.getPosition() < iterator.getEndIndex()) {
            lines.add(measurer.nextLayout(width));
        }
        return lines;
    }

    private static float totalHeight(List<TextLayout> lines) {
        float total = 0f;
        for (TextLayout line : lines) {
            total += line.getAscent() + line.getDescent() + line.getLeading();
        }
        return total;
    }
}