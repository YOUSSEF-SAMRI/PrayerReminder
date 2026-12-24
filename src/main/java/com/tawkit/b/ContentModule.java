package com.tawkit.b;

import com.tawkit.b.adhkar.AdhkarController;
import com.tawkit.b.adhkar.AdhkarSchedule;
import com.tawkit.b.admin.ContentsTab;
import com.tawkit.b.admin.SlidesTab;
import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;
import com.tawkit.b.rotation.ContentCoordinator;
import com.tawkit.b.rotation.ContentRotator;
import com.tawkit.b.rotation.PrayerContextTracker;
import com.tawkit.b.slides.SlideLibrary;
import com.tawkit.b.slides.SlideShowController;
import com.tawkit.b.storage.ContentFileStore;
import com.tawkit.b.storage.ContentManager;
import com.tawkit.b.storage.DefaultContents;
import com.tawkit.b.ui.ArabicFonts;
import com.tawkit.b.ui.MarqueeBanner;
import com.tawkit.b.ui.TextBanner;
import com.tawkit.core.AdminTab;
import com.tawkit.core.ConfigService;
import com.tawkit.core.EventBus;
import com.tawkit.core.I18n;
import com.tawkit.core.MainWindow;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Point d'entrée du module B : contenus religieux, bandeau, messages défilants, adhkar, slides et onglets admin. */
public final class ContentModule {

    private static final Duration MAX_DUA_WINDOW = Duration.ofMinutes(30);
    private static final int MAX_AFTER_ADHAN_SEC = 30 * 60;

    private final EventBus bus;
    private final ConfigService config;
    private final ContentManager manager;
    private final SlideLibrary slideLibrary;
    private final TextBanner banner = new TextBanner();
    private final MarqueeBanner ticker;
    private final ContentCoordinator coordinator;
    private final Timer timer;

    private ContentModule(EventBus bus, ConfigService config, Path dataDir) {
        this.bus = bus;
        this.config = config;
        this.manager = new ContentManager(new ContentFileStore(dataDir.resolve("contents.json")));
        this.slideLibrary = new SlideLibrary(dataDir.resolve("slides"));
        loadContents();
        this.ticker = new MarqueeBanner(this::announcementTexts,
                () -> config.getInt(MarqueeBanner.SPEED_KEY, MarqueeBanner.DEFAULT_SPEED));
        this.ticker.setPreferredSize(new Dimension(0, 44));

        PrayerContextTracker tracker = new PrayerContextTracker(
                Clock.systemDefaultZone(), afterAdhanDuration(config), MAX_DUA_WINDOW);
        this.coordinator = new ContentCoordinator(bus,
                new ContentRotator(manager.getRepository()), tracker,
                () -> SwingUtilities.invokeLater(this::showNext));   // le bus tourne hors du thread Swing

        this.timer = new Timer(0, event -> showNext());
        this.timer.setRepeats(false);
    }

    /** Étape 1 : crée le module, sans fenêtre. Permet d'obtenir les onglets admin avant l'ouverture de la fenêtre. */
    public static ContentModule create(EventBus bus, ConfigService config, Path dataDir) {
        Objects.requireNonNull(bus, "bus obligatoire");
        Objects.requireNonNull(config, "config obligatoire");
        Objects.requireNonNull(dataDir, "dataDir obligatoire");
        return new ContentModule(bus, config, dataDir);
    }

    /** Étape 2 (thread Swing) : pose le bandeau, les adhkar et les slides dans la fenêtre, puis démarre. */
    public void attach(MainWindow window) {
        JPanel zone = window.getBannerZone();
        zone.removeAll();                          // enlève l'étiquette provisoire
        zone.setLayout(new BorderLayout());
        zone.add(banner, BorderLayout.CENTER);
        zone.add(ticker, BorderLayout.SOUTH);      // messages défilants : visibles seulement s'il y en a

        banner.setBaseFont(ArabicFonts.forConfig(config));
        ticker.setBaseFont(ArabicFonts.forConfig(config));
        config.addListener("b.font", (key, value) ->            // changement de police sans redémarrage
                SwingUtilities.invokeLater(() -> {
                    banner.setBaseFont(ArabicFonts.forConfig(config));
                    ticker.setBaseFont(ArabicFonts.forConfig(config));
                }));

        AdhkarController adhkar = new AdhkarController(bus, config, manager.getRepository(), window.getOverlayZone());
        SlideShowController slides = new SlideShowController(bus, config, slideLibrary, window.getOverlayZone());
        adhkar.setOnSequenceFinished(slides::begin);   // les slides suivent les adhkar, jusqu'à la prière suivante
        slides.start();
        adhkar.start();

        coordinator.start();
        showNext();
        ticker.start();
    }

    /** Raccourci : create + attach (utilisé par la démo). */
    public static ContentModule install(MainWindow window, EventBus bus, ConfigService config, Path dataDir) {
        ContentModule module = create(bus, config, dataDir);
        module.attach(window);
        return module;
    }

    /** L'onglet « Contenus » de la fenêtre admin. */
    public AdminTab adminTab(I18n i18n) {
        return new ContentsTab(manager, i18n);
    }

    /** L'onglet « Slides » de la fenêtre admin. */
    public AdminTab slidesTab(I18n i18n) {
        return new SlidesTab(slideLibrary, i18n);
    }

    public ContentManager getManager() {
        return manager;
    }

    /** Textes des annonces actives, dans l'ordre de la liste. Vide si les messages défilants sont désactivés. */
    private List<String> announcementTexts() {
        if (!AdhkarSchedule.isEnabled(config, MarqueeBanner.ENABLED_KEY)) {
            return List.of();
        }
        List<String> texts = new ArrayList<>();
        for (ContentItem item : manager.getRepository().findActiveByType(ContentType.ANNOUNCEMENT)) {
            texts.add(item.getText());
        }
        return texts;
    }

    private void loadContents() {
        try {
            manager.start();
        } catch (IOException e) {
            System.err.println("Contenus : " + e.getMessage() + " (contenus par défaut utilisés en mémoire)");
            manager.getRepository().replaceAll(DefaultContents.load());
        }
    }

    private static Duration afterAdhanDuration(ConfigService config) {
        int seconds = config.getInt("b.dua.afterAdhan.sec", 60);
        return Duration.ofSeconds(Math.max(0, Math.min(MAX_AFTER_ADHAN_SEC, seconds)));
    }

    /** Affiche le contenu suivant, puis programme le suivant après la durée de son type. */
    private void showNext() {
        int seconds = 10;
        Optional<ContentItem> next = coordinator.chooseNext();
        if (next.isPresent()) {
            ContentItem item = next.get();
            banner.showText(item.getText());
            seconds = Math.max(1, config.getInt("b.rotate." + item.getType() + ".sec",
                    defaultSeconds(item.getType())));
        }
        timer.setInitialDelay(seconds * 1000);
        timer.restart();
    }

    private static int defaultSeconds(ContentType type) {
        return switch (type) {
            case HADITH -> 15;
            default -> 10;
        };
    }
}