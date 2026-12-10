package com.tawkit.a.service;

import com.tawkit.core.EventBus;
import java.time.ZonedDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Boucle de 500 ms qui publie sur l'EventBus les événements dus.
 * Elle tourne sur son propre thread (jamais sur le thread Swing) : les abonnés
 * doivent utiliser SwingUtilities.invokeLater pour l'affichage.
 */
public final class PrayerScheduler {

    private static final long PERIOD_MS = 500;

    private final EventEngine engine;
    private final EventBus bus;
    private final Supplier<ZonedDateTime> now;

    private ScheduledExecutorService executor;
    private volatile String lastError;

    public PrayerScheduler(EventEngine engine, EventBus bus, Supplier<ZonedDateTime> now) {
        this.engine = engine;
        this.bus = bus;
        this.now = now;
    }

    public synchronized void start() {
        if (executor != null) {
            return;                                     // déjà démarré
        }
        executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "tawkit-scheduler");
            t.setDaemon(true);                          // ne bloque pas la fermeture
            return t;
        });
        // WithFixedDelay : après une mise en veille, pas de rafale de ticks de rattrapage
        executor.scheduleWithFixedDelay(this::tick, 0, PERIOD_MS, TimeUnit.MILLISECONDS);
    }

    public synchronized void stop() {
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    /** Un tour de boucle. Visible pour les tests. Ne laisse jamais sortir d'exception. */
    void tick() {
        try {
            for (ScheduledEvent e : engine.poll(now.get())) {
                try {
                    bus.publish(e.toEvent());
                } catch (RuntimeException ex) {
                    report(ex);                         // un abonné qui plante ne bloque pas les autres
                }
            }
            lastError = null;
        } catch (RuntimeException ex) {
            report(ex);
        }
    }

    // Sans try/catch, une seule exception arrêterait la boucle en silence.
    private void report(RuntimeException ex) {
        String message = String.valueOf(ex);
        if (!message.equals(lastError)) {               // pas de répétition toutes les 500 ms
            System.err.println("PrayerScheduler: " + message);
            lastError = message;
        }
    }
}