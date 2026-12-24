package com.tawkit.b.ui;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.font.FontRenderContext;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Bande de messages défilants. Les messages passent l'un après l'autre. La liste est relue à chaque fin de
 * message : un message ajouté, modifié ou désactivé dans l'admin est pris en compte sans redémarrage.
 * La bande se cache toute seule quand il n'y a aucun message.
 */
public class MarqueeBanner extends JComponent {

    public static final String ENABLED_KEY = "b.marquee.enabled";
    public static final String SPEED_KEY = "b.marquee.speed";
    public static final int DEFAULT_SPEED = 80;

    private static final int FRAME_MS = 16;
    private static final int IDLE_MS = 1000;
    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);

    private final Supplier<List<String>> messages;
    private final IntSupplier speed;
    private final Timer timer = new Timer(IDLE_MS, event -> tick());

    private Font baseFont = new Font(Font.DIALOG, Font.PLAIN, 12);
    private List<String> current = List.of();
    private int index = -1;
    private String text;
    private TextLayout layout;
    private int layoutSize;
    private boolean rightToLeft;
    private double textWidth;
    private long startNanos;
    private double pixelsPerSecond = DEFAULT_SPEED;
    private boolean active;

    /**
     * @param messages fournit les textes à afficher (relu à chaque fin de message)
     * @param speed    fournit la vitesse en pixels par seconde (lue au début de chaque message)
     */
    public MarqueeBanner(Supplier<List<String>> messages, IntSupplier speed) {
        this.messages = Objects.requireNonNull(messages, "messages obligatoire");
        this.speed = Objects.requireNonNull(speed, "speed obligatoire");
        setOpaque(false);
        setVisible(false);
        timer.setCoalesce(true);
    }

    /** À appeler dans le thread Swing. */
    public void start() {
        advance();
        timer.start();
    }

    public void stop() {
        timer.stop();
    }

    /** Change la police (à appeler dans le thread Swing). */
    public void setBaseFont(Font font) {
        this.baseFont = Objects.requireNonNull(font, "font obligatoire").deriveFont(Font.PLAIN, 12f);
        if (text != null) {
            buildLayout();
        }
        repaint();
    }

    /** Message affiché en ce moment (null s'il n'y en a pas). */
    String currentText() {
        return text;
    }

    /** Passe au message suivant, après avoir relu la liste. */
    void advance() {
        List<String> fresh = clean(messages.get());
        if (fresh.isEmpty()) {
            current = fresh;
            index = -1;
            text = null;
            layout = null;
            setActive(false);
            return;
        }
        current = fresh;
        index = (index + 1) % current.size();
        text = current.get(index);
        pixelsPerSecond = MarqueeMotion.clampSpeed(speed.getAsInt());
        buildLayout();
        startNanos = System.nanoTime();
        setActive(true);
    }

    private void tick() {
        if (layout == null || elapsedSeconds() >= duration()) {
            advance();
        } else if (layoutSize != fontSize()) {
            buildLayout();                            // la zone a changé de taille : on garde la même position
        }
        if (active) {
            repaint();
        }
    }

    private double elapsedSeconds() {
        return (System.nanoTime() - startNanos) / 1_000_000_000.0;
    }

    private double duration() {
        return MarqueeMotion.durationSeconds(textWidth, Math.max(1, getWidth()), pixelsPerSecond);
    }

    private int fontSize() {
        int height = getHeight();
        return height <= 0 ? 28 : Math.max(14, Math.min(64, (int) Math.round(height * 0.55)));
    }

    private void buildLayout() {
        layoutSize = fontSize();
        rightToLeft = MarqueeMotion.isRightToLeft(text);
        AttributedString attributed = new AttributedString(text);
        attributed.addAttribute(TextAttribute.FONT, baseFont.deriveFont((float) layoutSize));
        attributed.addAttribute(TextAttribute.RUN_DIRECTION,
                rightToLeft ? TextAttribute.RUN_DIRECTION_RTL : TextAttribute.RUN_DIRECTION_LTR);
        layout = new TextLayout(attributed.getIterator(), FRC);
        textWidth = layout.getAdvance();
    }

    private void setActive(boolean value) {
        if (active != value) {
            active = value;
            setVisible(value);
            timer.setDelay(value ? FRAME_MS : IDLE_MS);
            revalidate();
            repaint();
        }
    }

    private static List<String> clean(List<String> raw) {
        List<String> result = new ArrayList<>();
        for (String message : raw) {
            if (message != null && !message.isBlank()) {
                result.add(message.strip().replaceAll("\\s+", " "));
            }
        }
        return result;
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (layout == null || getWidth() <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g2.setColor(getForeground());
            double x = MarqueeMotion.leftEdge(rightToLeft, textWidth, getWidth(), pixelsPerSecond, elapsedSeconds());
            float y = (getHeight() - (layout.getAscent() + layout.getDescent())) / 2f + layout.getAscent();
            layout.draw(g2, (float) x, y);
        } finally {
            g2.dispose();
        }
        Toolkit.getDefaultToolkit().sync();           // évite les saccades d'affichage sous Linux
    }
}