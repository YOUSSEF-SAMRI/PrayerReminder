package com.tawkit.a;

import com.tawkit.a.config.AConfig;
import com.tawkit.a.model.PhaseState;
import com.tawkit.a.model.Prayer;
import com.tawkit.a.provider.AdhanLibCalculator;
import com.tawkit.a.provider.AdjustedTimesProvider;
import com.tawkit.a.provider.AutoTimesProvider;
import com.tawkit.a.provider.FridayTimesProvider;
import com.tawkit.a.provider.ManualTimesProvider;
import com.tawkit.a.provider.PrayerTimesProvider;
import com.tawkit.a.provider.SwitchingTimesProvider;
import com.tawkit.a.service.CountdownController;
import com.tawkit.a.service.EventEngine;
import com.tawkit.a.service.NextPrayerResolver;
import com.tawkit.a.service.PhaseResolver;
import com.tawkit.a.service.PrayerClock;
import com.tawkit.a.service.PrayerScheduler;
import com.tawkit.a.ui.BlackoutOverlay;
import com.tawkit.a.ui.CountdownPanel;
import com.tawkit.a.ui.IqamaOverlay;
import com.tawkit.a.ui.PrayerTablePanel;
import com.tawkit.core.AppClock;
import com.tawkit.core.EventBus;
import com.tawkit.core.I18n;
import com.tawkit.core.MainWindow;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.function.Function;
import java.util.function.IntSupplier;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Point d'entrée du module A : une seule ligne dans Main.java. Il construit tout
 * (horaires, horloge, planificateur, écrans) et le démarre.
 */
public final class AModule {

    private static final int TICK_MS = 250;

    private final I18n i18n;
    private final PrayerTimesProvider provider;
    private final PrayerClock clock;
    private final PrayerTablePanel table;
    private final CountdownPanel countdown = new CountdownPanel();
    private final CountdownController controller;
    private final PhaseResolver phases;
    private final IqamaOverlay iqama;
    private final BlackoutOverlay blackout;
    private final EventEngine engine;
    private final PrayerScheduler scheduler;

    private LocalDate shownDate;
    private Prayer shownNext;

    private AModule(MainWindow window, I18n i18n, Function<String, String> config,
                    EventBus bus, IntSupplier clockOffsetMinutes) {
        this.i18n = i18n;

        // Horaires : manuels ou calculés (a.mode), corrigés (a.adjust / a.fixed),
        // puis la prière du vendredi (JUMUA) le vendredi
        PrayerTimesProvider manual = new ManualTimesProvider(config);
        PrayerTimesProvider auto = new AutoTimesProvider(new AdhanLibCalculator(), config, AppClock.ZONE);
        PrayerTimesProvider base = new AdjustedTimesProvider(
                new SwitchingTimesProvider(config, manual, auto), config);
        this.provider = new FridayTimesProvider(base, config);

        this.clock = new PrayerClock(AppClock.system(), clockOffsetMinutes);
        this.table = new PrayerTablePanel(key -> i18n.t(key));
        this.controller = new CountdownController(new NextPrayerResolver(provider));
        this.phases = new PhaseResolver(provider,
                p -> AConfig.iqamaDelay(p, config),
                () -> AConfig.iqamaMessageSeconds(config),
                () -> AConfig.blackoutMinutes(config));

        this.engine = new EventEngine(provider,
                () -> AConfig.beforeMinutes(config),
                p -> AConfig.iqamaDelay(p, config),
                () -> AConfig.afterIqamaSeconds(config));
        this.scheduler = new PrayerScheduler(engine, bus, clock::now);

        this.iqama = new IqamaOverlay(window.getOverlayZone(), i18n,
                prayer -> AConfig.iqamaMessage(prayer, config));
        this.blackout = new BlackoutOverlay(window.getOverlayZone(),
                state -> scheduler.endBlackoutNow(state.prayer(), state.end()));
    }

    /**
     * À appeler une fois, dans le thread Swing, après la création de la fenêtre.
     *
     * @param config             lit une clé de configuration (null ou "" si absente)
     * @param clockOffsetMinutes décalage d'horloge réglé par l'admin, en minutes
     */
    public static AModule install(MainWindow window, I18n i18n, Function<String, String> config,
                                  EventBus bus, IntSupplier clockOffsetMinutes) {
        AModule module = new AModule(window, i18n, config, bus, clockOffsetMinutes);

        JPanel zone = window.getTableZone();
        zone.removeAll();
        zone.setLayout(new BorderLayout(0, 8));
        zone.add(module.table, BorderLayout.CENTER);
        zone.add(module.countdown, BorderLayout.SOUTH);
        zone.applyComponentOrientation(i18n.orientation());

        i18n.addChangeListener(() -> {
            zone.applyComponentOrientation(i18n.orientation());
            module.table.refresh();
            module.iqama.refresh();
            module.tick();
        });

        module.tick();
        new Timer(TICK_MS, e -> module.tick()).start();
        module.scheduler.start();
        return module;
    }

    /**
     * À appeler (thread Swing) quand un réglage du module A change : horaires, mode,
     * ajustements, délais. Le planning et le compte à rebours sont recalculés tout de suite.
     */
    public void reload() {
        engine.invalidate();
        controller.invalidate();
        shownDate = null;                // force la mise à jour du tableau
        shownNext = null;
        tick();
    }

    /** Arrête le planificateur (fermeture de l'application). */
    public void stop() {
        scheduler.stop();
    }

    private void tick() {
        ZonedDateTime now = clock.now();
        try {
            CountdownController.View view = controller.tick(now);

            LocalDate date = now.toLocalDate();
            if (!date.equals(shownDate)) {
                table.show(provider.timesFor(date));
                shownDate = date;
                shownNext = null;
            }
            if (view.prayer() != shownNext) {
                table.highlight(view.prayer());
                shownNext = view.prayer();
            }
            String name = i18n.t(view.prayer().i18nKey());
            countdown.update(i18n.t("a.countdown.next", name), view.text());

            PhaseState phase = phases.at(now);
            iqama.update(phase, now);       // se ferme quand la phase n'est plus la sienne
            blackout.update(phase);         // puis l'écran noir prend le calque
        } catch (IllegalStateException e) {
            countdown.update(i18n.t("a.countdown.error"), "--:--:--");
        }
    }
}