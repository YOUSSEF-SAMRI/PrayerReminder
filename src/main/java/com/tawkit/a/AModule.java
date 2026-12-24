package com.tawkit.a;

import com.tawkit.a.config.AConfig;
import com.tawkit.a.model.PhaseState;
import com.tawkit.a.model.Prayer;
import com.tawkit.a.provider.PrayerTimesFactory;
import com.tawkit.a.provider.PrayerTimesProvider;
import com.tawkit.a.service.CountdownController;
import com.tawkit.a.service.EventEngine;
import com.tawkit.a.service.NextPrayerResolver;
import com.tawkit.a.service.PhaseResolver;
import com.tawkit.a.service.PrayerClock;
import com.tawkit.a.service.PrayerScheduler;
import com.tawkit.a.ui.AdhanOverlay;
import com.tawkit.a.ui.AdhanStyle;
import com.tawkit.a.ui.BlackoutOverlay;
import com.tawkit.a.ui.CountdownPanel;
import com.tawkit.a.ui.IqamaOverlay;
import com.tawkit.a.ui.PrayerTablePanel;
import com.tawkit.core.AppClock;
import com.tawkit.core.AudioDuration;
import com.tawkit.core.ConfigService;
import com.tawkit.core.EventBus;
import com.tawkit.core.I18n;
import com.tawkit.core.MainWindow;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.function.Function;
import java.util.function.IntSupplier;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
/**
 * Point d'entrée du module A : une seule ligne dans Main.java. Il construit tout
 * (horaires, horloge, planificateur, écrans), le démarre, et se recharge tout seul
 * quand une clé {@code a.*} de la configuration change.
 */
public final class AModule {

    private static final int TICK_MS = 250;
    private static final int RELOAD_DELAY_MS = 200;

    private final I18n i18n;
    private final PrayerTimesProvider provider;
    private final PrayerClock clock;
    private final PrayerTablePanel table;
    private final CountdownPanel countdown = new CountdownPanel();
    private final CountdownController controller;
    private final PhaseResolver phases;
    private final IqamaOverlay iqama;
    private final BlackoutOverlay blackout;
    private final AdhanOverlay adhan;
    private final EventEngine engine;
    private final PrayerScheduler scheduler;
    private final Timer reloadTimer;

    private LocalDate shownDate;
    private Prayer shownNext;

    private AModule(MainWindow window, I18n i18n, Function<String, String> config,
                    EventBus bus, IntSupplier clockOffsetMinutes) {
        this.i18n = i18n;
        this.provider = PrayerTimesFactory.create(config);

        this.clock = new PrayerClock(AppClock.system(), clockOffsetMinutes);
        this.table = new PrayerTablePanel(key -> i18n.t(key));
        this.controller = new CountdownController(new NextPrayerResolver(provider));
        this.phases = new PhaseResolver(provider,
                p -> AConfig.iqamaDelay(p, config),
                () -> AConfig.iqamaMessageSeconds(config),
                () -> AConfig.blackoutMinutes(config),
                p -> AConfig.adhanSeconds(config, AudioDuration.seconds(adhanFile(p, config))));

        this.engine = new EventEngine(provider,
                () -> AConfig.beforeMinutes(config),
                p -> AConfig.iqamaDelay(p, config),
                () -> AConfig.afterIqamaSeconds(config));
        this.scheduler = new PrayerScheduler(engine, bus, clock::now);

        this.iqama = new IqamaOverlay(window.getOverlayZone(), i18n,
                prayer -> AConfig.iqamaMessage(prayer, config));
        this.blackout = new BlackoutOverlay(window.getOverlayZone(),
                state -> scheduler.endBlackoutNow(state.prayer(), state.end()));

        this.adhan = new AdhanOverlay(window.getOverlayZone(), i18n,
                prayer -> AdhanStyle.from(prayer, config));

        this.reloadTimer = new Timer(RELOAD_DELAY_MS, e -> reload());
        this.reloadTimer.setRepeats(false);
    }

    /** Le fichier joué par AudioService pour cette prière (version Fajr si elle existe). */
    private static String adhanFile(Prayer prayer, Function<String, String> config) {
        if (prayer == Prayer.FAJR) {
            String fajr = config.apply("c.audio.adhanFajr");
            if (fajr != null && !fajr.isBlank()) {
                return fajr;
            }
        }
        return config.apply("c.audio.adhan");
    }

    /**
     * À appeler une fois, dans le thread Swing, après la création de la fenêtre.
     *
     * @param clockOffsetMinutes décalage d'horloge réglé par l'admin, en minutes
     */
    public static AModule install(MainWindow window, I18n i18n, ConfigService config,
                                  EventBus bus, IntSupplier clockOffsetMinutes) {
        Function<String, String> reader = key -> config.get(key, "");
        AModule module = new AModule(window, i18n, reader, bus, clockOffsetMinutes);

                JPanel zone = window.getTableZone();
        zone.removeAll();
        zone.setBorder(null);                                   // plus de cadre gris
        zone.setLayout(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.BOTH;
        c.weightx = 1;
        c.gridy = 0;                                            // carte principale, en haut
        c.weighty = 0.56;
        c.insets = new Insets(0, 0, 12, 0);
        zone.add(module.countdown, c);
        c.gridy = 1;                                            // les six cartes, dessous
        c.weighty = 0.44;
        c.insets = new Insets(0, 0, 0, 0);
        zone.add(module.table, c);
        zone.applyComponentOrientation(i18n.orientation());

        i18n.addChangeListener(() -> {
            zone.applyComponentOrientation(i18n.orientation());
            module.table.refresh();
            module.iqama.refresh();
            module.adhan.refresh();
            module.tick();
        });

        // Un réglage du module A a changé (admin, import, réinitialisation) : on recharge
        config.addListener("a.", (key, value) -> module.requestReload());

        module.tick();
        new Timer(TICK_MS, e -> module.tick()).start();
        module.scheduler.start();
        return module;
    }

    /**
     * Recalcule le planning et le compte à rebours avec les réglages actuels. Thread Swing.
     * Appelé automatiquement après un changement de clé {@code a.*}.
     */
    public void reload() {
        engine.invalidate();
        controller.invalidate();
        shownDate = null;                // force la mise à jour du tableau
        shownNext = null;
        adhan.refresh();
        tick();
    }

    /** Peut être appelé depuis n'importe quel thread ; regroupe les changements rapprochés. */
    private void requestReload() {
        SwingUtilities.invokeLater(reloadTimer::restart);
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
            adhan.update(phase);            // en dernier : les autres ont libéré le calque
        } catch (IllegalStateException e) {
            countdown.update(i18n.t("a.countdown.error"), "--:--:--");
        }
    }
}