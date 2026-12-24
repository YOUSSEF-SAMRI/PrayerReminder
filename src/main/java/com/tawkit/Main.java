package com.tawkit;
import com.tawkit.b.ContentModule;
import com.tawkit.core.AdminAccess;
import com.tawkit.core.AdminSettings;
import com.tawkit.core.AdminTab;
import com.tawkit.core.AppearanceTab;
import com.tawkit.core.AudioPlayer;
import com.tawkit.core.AudioService;
import com.tawkit.core.AudioTab;
import com.tawkit.core.AuditLog;
import com.tawkit.core.AuthService;
import com.tawkit.core.BackupTab;
import com.tawkit.core.EventBus;
import com.tawkit.core.FullscreenService;
import com.tawkit.core.GeneralTab;
import com.tawkit.core.HeaderPanel;
import com.tawkit.core.I18n;
import com.tawkit.core.LanguageService;
import com.tawkit.core.MainWindow;
import com.tawkit.core.OpenMeteoClient;
import com.tawkit.core.Pbkdf2AuthService;
import com.tawkit.core.PropertiesConfigService;
import com.tawkit.core.SettingsTransfer;
import com.tawkit.core.SimpleEventBus;
import com.tawkit.core.SoundPlayer;
import com.tawkit.core.ThemeService;
import com.tawkit.core.UiFontService;
import com.tawkit.core.WeatherCache;
import com.tawkit.core.WeatherPanel;
import com.tawkit.core.WeatherService;
import com.tawkit.core.WeatherTab;


import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import com.tawkit.a.AModule;
import com.tawkit.a.ui.HorairesTab;
import com.tawkit.a.ui.AdhanTab;

/**
 * Point d'entrée de l'application Tawkit.
 *
 * <p>Cette classe crée les services partagés, les assemble, puis démarre
 * l'interface graphique. C'est le seul endroit qui connaît toutes les classes :
 * les autres ne se connaissent qu'à travers des interfaces.</p>
 */
public class Main {

    /** Dossier des données de l'application : C:\Users\NOM\.tawkit */
    private static final Path DATA_DIR = Path.of(System.getProperty("user.home"), ".tawkit");

    /**
     * Lance l'application.
     *
     * <p>Tout se passe dans le thread d'affichage de Swing
     * (Event Dispatch Thread) grâce à {@link SwingUtilities#invokeLater(Runnable)}.</p>
     *
     * @param args arguments de la ligne de commande (non utilisés)
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::start);
    }

    private static void start() {
        // 1. Les services partagés
        PropertiesConfigService config = new PropertiesConfigService(DATA_DIR.resolve("config.properties"));
        EventBus bus = new SimpleEventBus();
        AuditLog audit = new AuditLog(DATA_DIR.resolve("audit.log"));
        AuthService auth = new Pbkdf2AuthService(config);
        AdminSettings settings = new AdminSettings(config, audit);
        I18n i18n = new I18n(config);                 // C10 : textes arabe, français, anglais
        SettingsTransfer transfer = new SettingsTransfer(config, audit, i18n);

        // 2. L'audio (C8) : un seul lecteur, partagé par le service et l'onglet admin,
        //    pour qu'un « Tester » ne se superpose jamais à un adhan en cours.
        AudioPlayer player = new SoundPlayer();
        new AudioService(bus, config, player,
                message -> System.err.println("Audio : " + message)); // s'abonne tout seul au bus

        // 3. Les onglets admin : un par module. Youssef et Meriem ajouteront le leur ici,
        //    avec leurs textes dans les trois fichiers i18n/messages_*.properties.
        ContentModule contents = ContentModule.create(bus, config, DATA_DIR);   // module B
        List<AdminTab> tabs = List.of(new GeneralTab(i18n), new AppearanceTab(i18n),
                new AudioTab(player, i18n), new WeatherTab(i18n), new BackupTab(transfer, i18n),
                contents.adminTab(i18n), contents.slidesTab(i18n),
                new HorairesTab(i18n), new AdhanTab(i18n));

        // 4. La fenêtre principale et l'accès admin
        MainWindow window = new MainWindow();
        AdminAccess admin = new AdminAccess(window, config, auth, audit, settings, tabs, i18n);
        admin.installShortcut();                      // F10

        // 5. L'en-tête (C6) remplace le libellé provisoire de la zone d'en-tête
        HeaderPanel header = new HeaderPanel(config);
        JPanel headerZone = window.getHeaderZone();
        headerZone.removeAll();                       // enlève « En-tête (module C) »
        headerZone.setLayout(new BorderLayout());     // la zone était centrée (GridBagLayout)
        headerZone.add(header, BorderLayout.CENTER);
        admin.bindDoubleClick(header.getNameLabel()); // double-clic sur le nom = admin

        // 6. La météo (C9) : 7 jours sous l'horloge. Les mises à jour se font sur un thread à
        //    part ; sans Internet, le dernier cache s'affiche, sans aucune erreur à l'écran.
        Executor weatherThread = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "tawkit-weather");
            t.setDaemon(true);                        // ne retient pas la fermeture de l'application
            return t;
        });
        WeatherService weather = new WeatherService(bus, config, new OpenMeteoClient(),
                new WeatherCache(DATA_DIR.resolve("weather.json")), weatherThread,
                message -> System.err.println(message));
        headerZone.add(new WeatherPanel(weather, i18n), BorderLayout.SOUTH);
        // 6 bis. Le bandeau de contenus religieux (module B)
        contents.attach(window);
        // 6 ter. Le module A (Youssef) : horaires, compte à rebours, iqama, écran noir, planificateur.
        //        Ces valeurs par défaut ne sont jamais écrites dans config.properties :
        //        l'onglet « Horaires » (F10) les remplace.
        config.setDefault("a.mode", "manual");
        config.setDefault("a.time.FAJR", "05:30");      // horaires provisoires, à remplacer
        config.setDefault("a.time.SHURUQ", "07:00");
        config.setDefault("a.time.DHUHR", "13:00");
        config.setDefault("a.time.ASR", "16:00");
        config.setDefault("a.time.MAGHRIB", "18:30");
        config.setDefault("a.time.ISHA", "20:00");
        AModule.install(window, i18n, config, bus, () -> config.getInt("c.clock.offsetMin", 0));
        // 7. Le thème et le fond d'écran (C7) : peignent toute la fenêtre, et la repeignent
        //    quand c.theme ou c.background.image change. Doit venir après les étapes qui
        //    remplissent les zones, pour les peindre aussi.
        ThemeService themes = new ThemeService(config, window.getContentPane(),
                window::setBackgroundImage);
        themes.apply();

        // 8. Le plein écran TV (C7) : appliqué avant l'ouverture, puis à chaque changement.
        FullscreenService fullscreen = new FullscreenService(config, window::setFullscreen);
        fullscreen.apply();

        // 9. La langue (C10) : sens de lecture et boutons des boîtes de dialogue, à chaud.
        LanguageService language = new LanguageService(i18n, window);
        language.apply();

        // 10. La police arabe choisie dans « Apparence », pour toutes les fenêtres.
        new UiFontService(config, i18n).install();

        window.setVisible(true);
        weather.start();                              // cache tout de suite, puis mise à jour Internet


    }
}