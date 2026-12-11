package com.tawkit.a;

import com.tawkit.a.config.AConfig;
import com.tawkit.a.model.PhaseState;
import com.tawkit.a.model.Prayer;
import com.tawkit.a.provider.PrayerTimesProvider;
import com.tawkit.a.service.CountdownController;
import com.tawkit.a.service.NextPrayerResolver;
import com.tawkit.a.service.PhaseResolver;
import com.tawkit.a.service.PrayerClock;
import com.tawkit.a.ui.CountdownPanel;
import com.tawkit.a.ui.IqamaOverlay;
import com.tawkit.a.ui.PrayerTablePanel;
import com.tawkit.core.I18n;
import com.tawkit.core.MainWindow;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.function.Function;
import javax.swing.JPanel;
import javax.swing.Timer;

/** Branche le module A dans la fenêtre principale. Une seule boucle de temps. */
public final class AModule {

    private static final int TICK_MS = 250;

    private final I18n i18n;
    private final PrayerTimesProvider provider;
    private final PrayerClock clock;
    private final PrayerTablePanel table;
    private final CountdownPanel countdown = new CountdownPanel();
    private final CountdownController controller;
    private final PhaseResolver phases;
    private final IqamaOverlay overlay;

    private LocalDate shownDate;
    private Prayer shownNext;

    private AModule(MainWindow window, I18n i18n, PrayerTimesProvider provider,
                    PrayerClock clock, Function<String, String> config) {
        this.i18n = i18n;
        this.provider = provider;
        this.clock = clock;
        this.table = new PrayerTablePanel(key -> i18n.t(key));
        this.controller = new CountdownController(new NextPrayerResolver(provider));
        this.phases = new PhaseResolver(provider,
                p -> AConfig.iqamaDelay(p, config),
                () -> AConfig.iqamaMessageSeconds(config),
                () -> AConfig.blackoutMinutes(config));
        this.overlay = new IqamaOverlay(window.getOverlayZone(), i18n,
                () -> config.apply(AConfig.KEY_IQAMA_MESSAGE));
    }

    /**
     * À appeler une fois, dans le thread Swing, après la création de la fenêtre.
     *
     * @param config lit une clé de configuration (peut renvoyer null ou "" si absente)
     */
    public static AModule install(MainWindow window, I18n i18n, PrayerTimesProvider provider,
                                  PrayerClock clock, Function<String, String> config) {
        AModule module = new AModule(window, i18n, provider, clock, config);

        JPanel zone = window.getTableZone();
        zone.removeAll();
        zone.setLayout(new BorderLayout(0, 8));
        zone.add(module.table, BorderLayout.CENTER);
        zone.add(module.countdown, BorderLayout.SOUTH);
        zone.applyComponentOrientation(i18n.orientation());

        i18n.addChangeListener(() -> {
            zone.applyComponentOrientation(i18n.orientation());
            module.table.refresh();
            module.overlay.refresh();
            module.tick();
        });

        module.tick();
        new Timer(TICK_MS, e -> module.tick()).start();
        return module;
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
            overlay.update(phase, now);
        } catch (IllegalStateException e) {
            countdown.update(i18n.t("a.countdown.error"), "--:--:--");
        }
    }
}