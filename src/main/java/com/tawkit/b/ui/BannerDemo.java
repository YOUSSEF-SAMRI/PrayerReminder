package com.tawkit.b.ui;

import com.tawkit.b.ContentModule;
import com.tawkit.core.Event;
import com.tawkit.core.EventBus;
import com.tawkit.core.EventType;
import com.tawkit.core.MainWindow;
import com.tawkit.core.PropertiesConfigService;
import com.tawkit.core.SimpleEventBus;
import com.tawkit.b.model.ContentContext;
import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;

import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Démo du module B dans la vraie fenêtre : des boutons simulent les événements d'Youssef. */
public class BannerDemo {

    public static void main(String[] args) throws IOException {
        Path dir = Files.createTempDirectory("tawkit-demo");          // dossier jetable, données neuves
        createDemoSlides(dir.resolve("slides"));
        PropertiesConfigService config = new PropertiesConfigService(dir.resolve("config.properties"));
        config.set("b.dua.afterAdhan.sec", "10");                       // démo rapide
        config.set("b.adhkar.minutes", "1");                            // 1 minute chacune
        config.set("b.adhkar.morning.minutes", "1");
        config.set("b.adhkar.evening.minutes", "1");
        config.set("b.slides.sec", "3");
        config.set("b.marquee.speed", "120");                           // messages défilants plus rapides                                // une slide toutes les 3 secondes
        EventBus bus = new SimpleEventBus();

        SwingUtilities.invokeLater(() -> {
            MainWindow window = new MainWindow();
                        ContentModule module = ContentModule.install(window, bus, config, dir);
            module.getManager().getRepository().add(new ContentItem(ContentType.ANNOUNCEMENT,
                    "نص تجريبي لإعلان يعرض على المصلين بعد الصلاة", null, ContentContext.ANY, null));
            module.getManager().getRepository().add(new ContentItem(ContentType.ANNOUNCEMENT,
                    "Annonce d'essai : réunion des bénévoles après la prière", null, ContentContext.ANY, null));

            JPanel zone = window.getTableZone();
            zone.removeAll();
            zone.setLayout(new FlowLayout());
            zone.add(button("Simuler l'adhan (Fajr)",
                    () -> bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "FAJR"))));
            zone.add(button("Simuler l'iqama",
                    () -> bus.publish(Event.of(EventType.IQAMA))));
            zone.add(button("Fin de prière (adhkar puis slides)",
                    () -> bus.publish(Event.of(EventType.PRAYER_END))));
            zone.add(button("Fin de Fajr (adhkar + matin, puis slides)",
                    () -> bus.publish(Event.ofPrayer(EventType.PRAYER_END, "FAJR"))));
            zone.add(button("Fin d'Asr (adhkar + soir, puis slides)",
                    () -> bus.publish(Event.ofPrayer(EventType.PRAYER_END, "ASR"))));

            window.setVisible(true);
        });
    }

    private static JButton button(String label, Runnable action) {
        JButton button = new JButton(label);
        button.addActionListener(e -> action.run());
        return button;
    }

    /** Trois images de couleurs différentes pour la démonstration. */
    private static void createDemoSlides(Path folder) throws IOException {
        Files.createDirectories(folder);
        Color[] colors = {new Color(0x1B5E20), new Color(0x0D47A1), new Color(0x4A148C)};
        for (int n = 0; n < colors.length; n++) {
            BufferedImage image = new BufferedImage(960, 540, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            try {
                g.setColor(colors[n]);
                g.fillRect(0, 0, 960, 540);
                g.setColor(Color.WHITE);
                g.setFont(new Font(Font.DIALOG, Font.BOLD, 120));
                g.drawString("Slide " + (n + 1), 260, 300);
            } finally {
                g.dispose();
            }
            ImageIO.write(image, "png", folder.resolve("slide-" + (n + 1) + ".png").toFile());
        }
    }
}