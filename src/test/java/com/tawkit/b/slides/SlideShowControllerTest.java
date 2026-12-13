package com.tawkit.b.slides;

import com.tawkit.core.ConfigListener;
import com.tawkit.core.ConfigService;
import com.tawkit.core.Event;
import com.tawkit.core.EventBus;
import com.tawkit.core.EventType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import javax.swing.JPanel;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class SlideShowControllerTest {

    /** Fausse configuration : un dictionnaire en mémoire. */
    private static final class MapConfig implements ConfigService {
        private final Map<String, String> values = new HashMap<>();

        @Override
        public String get(String key, String defaultValue) {
            return values.getOrDefault(key, defaultValue);
        }

        @Override
        public int getInt(String key, int defaultValue) {
            try {
                return Integer.parseInt(values.get(key));
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }

        @Override
        public void set(String key, String value) {
            values.put(key, value);
        }

        @Override
        public void save() {
        }

        @Override
        public void addListener(String prefix, ConfigListener listener) {
        }
    }

    /** Faux bus : ne fait rien. */
    private static final class BusSansEffet implements EventBus {
        @Override
        public void publish(Event event) {
        }

        @Override
        public void subscribe(EventType type, Consumer<Event> handler) {
        }
    }

    @TempDir
    Path dossier;

    private MapConfig config;
    private JPanel calque;
    private SlideShowController diaporama;

    @BeforeEach
    void preparer() {
        config = new MapConfig();
        calque = new JPanel();
        calque.setVisible(false);
        diaporama = new SlideShowController(new BusSansEffet(), config, new SlideLibrary(dossier), calque);
    }

    private void ajouterImage(String nom) throws IOException {
        ImageIO.write(new BufferedImage(40, 20, BufferedImage.TYPE_INT_RGB), "png", dossier.resolve(nom).toFile());
    }

    @Test
    void sansImageRienNeSAffiche() {
        diaporama.begin();

        assertFalse(calque.isVisible());
    }

    @Test
    void uneSeuleImageIllisibleEstIgnoreeEtRienNeSAffiche() throws IOException {
        Files.write(dossier.resolve("cassee.png"), new byte[] {1, 2, 3});

        diaporama.begin();

        assertFalse(calque.isVisible());
    }

    @Test
    void desactiveRienNeSAffiche() throws IOException {
        ajouterImage("ok.png");
        config.set(SlideShowController.ENABLED_KEY, "false");

        diaporama.begin();

        assertFalse(calque.isVisible());
    }

    @Test
    void uneImageLisibleAfficheLeCalquePuisStopLeLibere() throws IOException {
        ajouterImage("ok.png");

        diaporama.begin();
        assertTrue(calque.isVisible());
        assertEquals(1, calque.getComponentCount());

        diaporama.stop();
        assertFalse(calque.isVisible());
        assertEquals(0, calque.getComponentCount());
    }

    @Test
    void unCalqueDejaVisibleNEstPasEcraseNiFermeParStop() throws IOException {
        ajouterImage("ok.png");
        calque.setVisible(true);

        diaporama.begin();
        diaporama.stop();

        assertEquals(0, calque.getComponentCount());
        assertTrue(calque.isVisible());
    }
}