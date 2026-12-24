package com.tawkit.b.slides;

import com.tawkit.b.adhkar.AdhkarSchedule;
import com.tawkit.core.ConfigService;
import com.tawkit.core.EventBus;
import com.tawkit.core.EventType;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Affiche les slides sur le calque plein écran, de la fin des adhkar jusqu'à la prière suivante. */
public class SlideShowController {

    public static final String ENABLED_KEY = "b.slides.enabled";
    public static final String SECONDS_KEY = "b.slides.sec";

    private static final int DEFAULT_SECONDS = 10;
    private static final int MAX_SECONDS = 600;

    private final EventBus bus;
    private final ConfigService config;
    private final SlideLibrary library;
    private final JPanel overlay;
    private final SlidePanel panel = new SlidePanel(this::stop);
    private final Timer timer = new Timer(DEFAULT_SECONDS * 1000, event -> tick());

    private List<Path> slides = List.of();
    private int index;

    public SlideShowController(EventBus bus, ConfigService config, SlideLibrary library, JPanel overlay) {
        this.bus = Objects.requireNonNull(bus, "bus obligatoire");
        this.config = Objects.requireNonNull(config, "config obligatoire");
        this.library = Objects.requireNonNull(library, "library obligatoire");
        this.overlay = Objects.requireNonNull(overlay, "overlay obligatoire");
    }

    /** S'abonne à l'adhan : la prière suivante arrive, les slides s'arrêtent. Le bus tourne hors du thread Swing. */
    public void start() {
        bus.subscribe(EventType.PRAYER_TIME, event -> SwingUtilities.invokeLater(this::stop));
    }

    /** À appeler dans le thread Swing, à la fin des adhkar. */
    public void begin() {
        if (timer.isRunning()) {
            return;
        }
        if (!AdhkarSchedule.isEnabled(config, ENABLED_KEY)) {
            return;
        }
        if (overlay.isVisible()) {
            return;                                   // un autre calque est affiché
        }
        slides = library.list();
        index = 0;
        if (!showNextReadable()) {
            return;                                   // aucune image lisible : rien à afficher
        }
        overlay.removeAll();
        overlay.add(panel, BorderLayout.CENTER);
        overlay.setVisible(true);
        overlay.revalidate();
        overlay.repaint();

        int delay = seconds() * 1000;
        timer.setDelay(delay);
        timer.setInitialDelay(delay);
        timer.start();
    }

    /** Arrête les slides et libère le calque (seulement s'il nous appartient). */
    public void stop() {
        timer.stop();
        if (panel.getParent() == overlay) {
            overlay.setVisible(false);
            overlay.removeAll();
            overlay.revalidate();
            overlay.repaint();
        }
    }

    private void tick() {
        if (!panel.isShowing()) {
            timer.stop();                             // un autre calque a pris la place : on s'efface
            return;
        }
        if (!showNextReadable()) {
            stop();
        }
    }

    /** Passe à la prochaine slide lisible. Une image illisible est ignorée. */
    private boolean showNextReadable() {
        for (int attempt = 0; attempt < slides.size(); attempt++) {
            Path file = slides.get(index % slides.size());
            index++;
            Optional<BufferedImage> image = SlideImages.load(file);
            if (image.isPresent()) {
                panel.setImage(image.get());
                return true;
            }
        }
        return false;
    }

    private int seconds() {
        return Math.max(1, Math.min(MAX_SECONDS, config.getInt(SECONDS_KEY, DEFAULT_SECONDS)));
    }
}