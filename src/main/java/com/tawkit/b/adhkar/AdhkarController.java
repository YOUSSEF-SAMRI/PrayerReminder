package com.tawkit.b.adhkar;
import com.tawkit.b.ui.ArabicFonts;
import com.tawkit.a.model.Prayer;
import com.tawkit.b.model.ContentContext;
import com.tawkit.b.rotation.ContentCoordinator;
import com.tawkit.b.storage.ContentRepository;
import com.tawkit.core.ConfigService;
import com.tawkit.core.EventBus;
import com.tawkit.core.EventType;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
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
    private final Deque<ContentContext> pending = new ArrayDeque<>();   // séries qui restent à afficher

        private AdhkarPlan plan;
    private long startNanos;
    private Runnable onSequenceFinished = () -> { };     // appelé quand toutes les séries sont terminées;

    public AdhkarController(EventBus bus, ConfigService config, ContentRepository repository, JPanel overlay) {
        this.bus = Objects.requireNonNull(bus, "bus obligatoire");
        this.config = Objects.requireNonNull(config, "config obligatoire");
        this.repository = Objects.requireNonNull(repository, "repository obligatoire");
        this.overlay = Objects.requireNonNull(overlay, "overlay obligatoire");
    }
    /** Action à lancer quand toutes les séries d'adhkar sont terminées (par exemple : afficher les slides). */
    public void setOnSequenceFinished(Runnable action) {
        this.onSequenceFinished = Objects.requireNonNull(action, "action obligatoire");
    }
    /** S'abonne à PRAYER_END. Le bus tourne hors du thread Swing : on repasse par invokeLater. */
    public void start() {
        bus.subscribe(EventType.PRAYER_END,
                event -> SwingUtilities.invokeLater(() -> onPrayerEnd(event.prayer())));
    }

    /** À appeler dans le thread Swing. prayerName peut être null (prière inconnue). */
    void onPrayerEnd(String prayerName) {
        if (timer.isRunning()) {
            return;                                   // une session est déjà en cours
        }
        Optional<Prayer> prayer = ContentCoordinator.parsePrayer(prayerName);
        pending.clear();
        pending.addAll(AdhkarSchedule.contextsAfter(prayer,
                AdhkarSchedule.isEnabled(config, AdhkarSchedule.MORNING_ENABLED_KEY),
                AdhkarSchedule.isEnabled(config, AdhkarSchedule.EVENING_ENABLED_KEY)));
        startNext();
    }

    /** Lance la première série qui a des étapes ; passe à la suivante s'il n'y en a pas. */
       /** Lance la première série qui a des étapes ; passe à la suivante s'il n'y en a pas. */
    private void startNext() {
        while (!pending.isEmpty()) {
            if (overlay.isVisible()) {
                pending.clear();                      // un autre calque est affiché (priorité : écran noir, iqama, adhkar)
                return;
            }
            if (begin(pending.poll())) {
                return;
            }
        }
        onSequenceFinished.run();                     // plus rien à afficher : la suite peut commencer
    }

    /** @return true si l'écran a été affiché, false s'il n'y a rien à afficher pour cette série */
    private boolean begin(ContentContext context) {
        try {
            Optional<AdhkarPlan> created = AdhkarPlan.create(repository, context, duration(context));
            if (created.isEmpty()) {
                return false;                         // aucun dhikr pour cette série
            }
            plan = created.get();
        } catch (IllegalArgumentException e) {
            System.err.println("Adhkar : " + e.getMessage());
            return false;
        }
        screen.setTextFont(ArabicFonts.forConfig(config));
        screen.reset();
        overlay.removeAll();
        overlay.add(screen, BorderLayout.CENTER);
        overlay.setVisible(true);
        overlay.revalidate();
        overlay.repaint();
        startNanos = System.nanoTime();
        tick();
        timer.start();
        return true;
    }

    private void tick() {
        if (timer.isRunning() && !screen.isShowing()) {
            finish(false);                            // un autre calque a pris la place : on s'efface
            return;
        }
        Duration elapsed = Duration.ofNanos(System.nanoTime() - startNanos);
        Optional<AdhkarPlan.Frame> frame = plan.frameAt(elapsed);
        if (frame.isEmpty()) {
            finish(true);
            return;
        }
        screen.show(frame.get());
    }

    /** @param completed true si la série est allée jusqu'au bout : on enchaîne alors avec la suivante */
    private void finish(boolean completed) {
        timer.stop();
        if (screen.getParent() == overlay) {          // on ne ferme que NOTRE écran
            overlay.setVisible(false);
            overlay.removeAll();
            overlay.revalidate();
            overlay.repaint();
        }
        if (completed) {
            startNext();
        } else {
            pending.clear();
        }
    }

    private Duration duration(ContentContext context) {
        int minutes = config.getInt(AdhkarSchedule.minutesKey(context), DEFAULT_MINUTES);
        return Duration.ofMinutes(Math.max(1, Math.min(MAX_MINUTES, minutes)));
    }
}