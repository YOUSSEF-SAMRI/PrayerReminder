package com.tawkit;

import com.tawkit.core.AdminAccess;
import com.tawkit.core.AdminSettings;
import com.tawkit.core.AdminTab;
import com.tawkit.core.AuditLog;
import com.tawkit.core.AuthService;
import com.tawkit.core.ConfigService;
import com.tawkit.core.GeneralTab;
import com.tawkit.core.HeaderPanel;
import com.tawkit.core.MainWindow;
import com.tawkit.core.Pbkdf2AuthService;
import com.tawkit.core.PropertiesConfigService;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.nio.file.Path;
import java.util.List;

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
        ConfigService config = new PropertiesConfigService(DATA_DIR.resolve("config.properties"));
        AuditLog audit = new AuditLog(DATA_DIR.resolve("audit.log"));
        AuthService auth = new Pbkdf2AuthService(config);
        AdminSettings settings = new AdminSettings(config, audit);

        // 2. Les onglets admin : un par module. Youssef et Meriem ajouteront le leur ici.
        List<AdminTab> tabs = List.of(new GeneralTab());

        // 3. La fenêtre principale et l'accès admin
        MainWindow window = new MainWindow();
        AdminAccess admin = new AdminAccess(window, config, auth, audit, settings, tabs);
        admin.installShortcut();                      // F10

        // 4. L'en-tête (C6) remplace le libellé provisoire de la zone d'en-tête
        HeaderPanel header = new HeaderPanel(config);
        JPanel headerZone = window.getHeaderZone();
        headerZone.removeAll();                       // enlève « En-tête (module C) »
        headerZone.setLayout(new BorderLayout());     // la zone était centrée (GridBagLayout)
        headerZone.add(header, BorderLayout.CENTER);
        admin.bindDoubleClick(header.getNameLabel()); // double-clic sur le nom = admin

        window.setVisible(true);
    }
}