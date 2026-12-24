package com.tawkit.b.adhkar;

import com.tawkit.b.ui.TextBanner;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;

/** Écran plein écran des adhkar : numéro d'étape, texte arabe, compteur. */
public class AdhkarScreen extends JPanel {

    private static final Color BACKGROUND = new Color(0x10, 0x18, 0x20);

    private final TextBanner banner = new TextBanner();
    private final JLabel progress = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel counter = new JLabel(" ", SwingConstants.CENTER);
    private int shownStep = -1;

    public AdhkarScreen() {
        super(new BorderLayout(0, 16));
        setBackground(BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(32, 32, 32, 32));

        banner.setForeground(Color.WHITE);
        progress.setForeground(new Color(0xB0, 0xBE, 0xC5));
        progress.setFont(progress.getFont().deriveFont(Font.PLAIN, 24f));
        counter.setForeground(Color.WHITE);
        counter.setFont(counter.getFont().deriveFont(Font.BOLD, 72f));

        add(progress, BorderLayout.NORTH);
        add(banner, BorderLayout.CENTER);
        add(counter, BorderLayout.SOUTH);
    }

    /** À appeler dans le thread Swing. Le fondu du texte ne se relance que quand l'étape change. */
    public void show(AdhkarPlan.Frame frame) {
        if (frame.stepIndex() != shownStep) {
            shownStep = frame.stepIndex();
            banner.showText(frame.item().getText());
            progress.setText((frame.stepIndex() + 1) + " / " + frame.stepCount());
        }
        counter.setText(frame.repetitions() > 1 ? frame.count() + " / " + frame.repetitions() : " ");
    }
    /** Police du texte arabe (à appeler dans le thread Swing). */
    public void setTextFont(Font font) {
        banner.setBaseFont(font);
    }
    /** Prépare une nouvelle session : la première étape sera réaffichée. */
    public void reset() {
        shownStep = -1;
    }
}