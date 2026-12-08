package com.tawkit.b;
import com.tawkit.b.adhkar.AdhkarController;
import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;
import com.tawkit.b.rotation.ContentCoordinator;
import com.tawkit.b.rotation.ContentRotator;
import com.tawkit.b.rotation.PrayerContextTracker;
import com.tawkit.b.storage.ContentFileStore;
import com.tawkit.b.storage.ContentManager;
import com.tawkit.b.storage.DefaultContents;
import com.tawkit.b.ui.TextBanner;
import com.tawkit.core.ConfigService;
import com.tawkit.core.EventBus;
import com.tawkit.core.MainWindow;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;

/** Point d'entrée du module B : branche les contenus religieux dans la fenêtre principale. */
public final class ContentModule {

    private static final Duration MAX_DUA_WINDOW = Duration.ofMinutes(30);
    private static final int MAX_AFTER_ADHAN_SEC = 30 * 60;

    private final ConfigService config;
    private final ContentManager manager;
    private final TextBanner banner = new TextBanner();
    private final ContentCoordinator coordinator;
    private final Timer timer;

    private ContentModule(MainWindow window, EventBus bus, ConfigService config, Path dataDir) {
        this.config = config;
        this.manager = new ContentManager(new ContentFileStore(dataDir.resolve("contents.json")));
        loadContents();

        PrayerContextTracker tracker = new PrayerContextTracker(
                Clock.systemDefaultZone(), afterAdhanDuration(config), MAX_DUA_WINDOW);
        this.coordinator = new ContentCoordinator(bus,
                new ContentRotator(manager.getRepository()), tracker,
                () -> SwingUtilities.invokeLater(this::showNext));   // le bus tourne hors du thread Swing

        this.timer = new Timer(0, event -> showNext());
        this.timer.setRepeats(false);

        JPanel zone = window.getBannerZone();
        zone.removeAll();                          // enlève l'étiquette provisoire
        zone.setLayout(new BorderLayout());
        zone.add(banner, BorderLayout.CENTER);
    }

    /** À appeler depuis le thread Swing, avant la création du thème (pour qu'il peigne aussi le bandeau). */
       public static ContentModule install(MainWindow window, EventBus bus, ConfigService config, Path dataDir) {
        ContentModule module = new ContentModule(window, bus, config, dataDir);
        module.coordinator.start();
        new AdhkarController(bus, config, module.manager.getRepository(), window.getOverlayZone()).start();
        module.showNext();
        return module;
    }

    /** Pour l'éditeur admin (B5) : accès au gestionnaire de contenus. */
    public ContentManager getManager() {
        return manager;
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