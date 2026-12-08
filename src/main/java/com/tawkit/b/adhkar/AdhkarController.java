package com.tawkit.b.adhkar;

import com.tawkit.b.model.ContentContext;
import com.tawkit.b.storage.ContentRepository;
import com.tawkit.core.ConfigService;
import com.tawkit.core.EventBus;
import com.tawkit.core.EventType;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

/** Affiche les adhkar sur le calque plein écran après la prière (événement PRAYER_END). */
public class AdhkarController {

    private static final int DEFAULT_MINUTES = 5;
    private static final int MAX_MINUTES = 30;
    private static final int TICK_MS = 200;

    private final EventBus bus;
    private final ConfigService config;
    private final ContentRepository repository;
    private final JPanel overlay;
    private final AdhkarScreen screen = new AdhkarScreen();
    private final Timer timer = new Timer(TICK_MS, event -> tick());

    private AdhkarPlan plan;
    private long startNanos;

    public AdhkarController(EventBus bus, ConfigService config, ContentRepository repository, JPanel overlay) {
        this.bus = Objects.requireNonNull(bus, "bus obligatoire");
        this.config = Objects.requireNonNull(config, "config obligatoire");
        this.repository = Objects.requireNonNull(repository, "repository obligatoire");
        this.overlay = Objects.requireNonNull(overlay, "overlay obligatoire");
    }

    /** S'abonne à PRAYER_END. Le bus tourne hors du thread Swing : on repasse par invokeLater. */
    public void start() {
        bus.subscribe(EventType.PRAYER_END,
                event -> SwingUtilities.invokeLater(() -> begin(ContentContext.AFTER_PRAYER)));
    }

    /** À appeler dans le thread Swing. */
    void begin(ContentContext context) {
        if (timer.isRunning()) {
            return;                                   // une session est déjà en cours
        }
        if (overlay.isVisible()) {
            return;                                   // un autre calque est affiché (priorité : écran noir, iqama, adhkar)
        }
        try {
            Optional<AdhkarPlan> created = AdhkarPlan.create(repository, context, duration());
            if (created.isEmpty()) {
                return;                               // aucun dhikr pour ce contexte
            }
            plan = created.get();
        } catch (IllegalArgumentException e) {
            System.err.println("Adhkar : " + e.getMessage());
            return;
        }
        screen.reset();
        overlay.removeAll();
        overlay.add(screen, BorderLayout.CENTER);
        overlay.setVisible(true);
        overlay.revalidate();
        overlay.repaint();
        startNanos = System.nanoTime();
        tick();
        timer.start();
    }

    private void tick() {
        if (timer.isRunning() && !screen.isShowing()) {
            finish();                                 // un autre calque a pris la place : on s'efface
            return;
        }
        Duration elapsed = Duration.ofNanos(System.nanoTime() - startNanos);
        Optional<AdhkarPlan.Frame> frame = plan.frameAt(elapsed);
        if (frame.isEmpty()) {
            finish();
            return;
        }
        screen.show(frame.get());
    }

    private void finish() {
        timer.stop();
        if (screen.getParent() == overlay) {          // on ne ferme que NOTRE écran
            overlay.setVisible(false);
            overlay.removeAll();
            overlay.revalidate();
            overlay.repaint();
        }
    }

    private Duration duration() {
        int minutes = config.getInt("b.adhkar.minutes", DEFAULT_MINUTES);
        return Duration.ofMinutes(Math.max(1, Math.min(MAX_MINUTES, minutes)));
    }
}