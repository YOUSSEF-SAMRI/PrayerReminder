package com.tawkit.b.ui;

import com.tawkit.b.ContentModule;
import com.tawkit.core.Event;
import com.tawkit.core.EventBus;
import com.tawkit.core.EventType;
import com.tawkit.core.MainWindow;
import com.tawkit.core.PropertiesConfigService;
import com.tawkit.core.SimpleEventBus;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.FlowLayout;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Démo du module B dans la vraie fenêtre : deux boutons simulent les événements d'Youssef. */
public class BannerDemo {

    public static void main(String[] args) throws IOException {
        Path dir = Files.createTempDirectory("tawkit-demo");          // dossier jetable, données neuves
        PropertiesConfigService config = new PropertiesConfigService(dir.resolve("config.properties"));
        config.set("b.dua.afterAdhan.sec", "10");                       // 10 s pour que la démo soit rapide
        EventBus bus = new SimpleEventBus();

        SwingUtilities.invokeLater(() -> {
            MainWindow window = new MainWindow();
            ContentModule.install(window, bus, config, dir);

            JButton adhan = new JButton("Simuler l'adhan (Fajr)");
            adhan.addActionListener(e -> bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "FAJR")));
            JButton iqama = new JButton("Simuler l'iqama");
            iqama.addActionListener(e -> bus.publish(Event.of(EventType.IQAMA)));

            JPanel zone = window.getTableZone();
            zone.removeAll();
            zone.setLayout(new FlowLayout());
            zone.add(adhan);
            zone.add(iqama);

            window.setVisible(true);
        });
    }
}