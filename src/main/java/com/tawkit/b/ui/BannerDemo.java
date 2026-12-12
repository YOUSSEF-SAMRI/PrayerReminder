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

/** Démo du module B dans la vraie fenêtre : des boutons simulent les événements d'Youssef. */
public class BannerDemo {

    public static void main(String[] args) throws IOException {
        Path dir = Files.createTempDirectory("tawkit-demo");          // dossier jetable, données neuves
        PropertiesConfigService config = new PropertiesConfigService(dir.resolve("config.properties"));
        config.set("b.dua.afterAdhan.sec", "10");                       // démo rapide
        config.set("b.adhkar.minutes", "1");                            // 1 minute chacune
        config.set("b.adhkar.morning.minutes", "1");
        config.set("b.adhkar.evening.minutes", "1");
        EventBus bus = new SimpleEventBus();

        SwingUtilities.invokeLater(() -> {
            MainWindow window = new MainWindow();
            ContentModule.install(window, bus, config, dir);

            JPanel zone = window.getTableZone();
            zone.removeAll();
            zone.setLayout(new FlowLayout());
            zone.add(button("Simuler l'adhan (Fajr)",
                    () -> bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "FAJR"))));
            zone.add(button("Simuler l'iqama",
                    () -> bus.publish(Event.of(EventType.IQAMA))));
            zone.add(button("Fin de prière (nom inconnu)",
                    () -> bus.publish(Event.of(EventType.PRAYER_END))));
            zone.add(button("Fin de Fajr (adhkar + matin)",
                    () -> bus.publish(Event.ofPrayer(EventType.PRAYER_END, "FAJR"))));
            zone.add(button("Fin d'Asr (adhkar + soir)",
                    () -> bus.publish(Event.ofPrayer(EventType.PRAYER_END, "ASR"))));

            window.setVisible(true);
        });
    }

    private static JButton button(String label, Runnable action) {
        JButton button = new JButton(label);
        button.addActionListener(e -> action.run());
        return button;
    }
}