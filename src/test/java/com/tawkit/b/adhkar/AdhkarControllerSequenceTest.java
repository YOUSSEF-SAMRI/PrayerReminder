package com.tawkit.b.adhkar;

import com.tawkit.b.storage.ContentRepository;
import com.tawkit.core.Event;
import com.tawkit.core.EventBus;
import com.tawkit.core.EventType;
import org.junit.jupiter.api.Test;

import javax.swing.JPanel;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class AdhkarControllerSequenceTest {

    /** Faux bus : ne fait rien. */
    private static final class BusSansEffet implements EventBus {
        @Override
        public void publish(Event event) {
        }

        @Override
        public void subscribe(EventType type, Consumer<Event> handler) {
        }
    }

    @Test
    void leRappelDeFinEstAppeleQuandAucuneSerieNAdeEtape() {
        JPanel calque = new JPanel();
        calque.setVisible(false);
        AdhkarController controleur = new AdhkarController(new BusSansEffet(), new MapConfig(),
                new ContentRepository(), calque);
        int[] appels = {0};
        controleur.setOnSequenceFinished(() -> appels[0]++);

        controleur.onPrayerEnd("FAJR");

        assertEquals(1, appels[0]);
    }

    @Test
    void sansRappelQuandUnAutreCalqueEstAffiche() {
        JPanel calque = new JPanel();
        calque.setVisible(true);
        AdhkarController controleur = new AdhkarController(new BusSansEffet(), new MapConfig(),
                new ContentRepository(), calque);
        int[] appels = {0};
        controleur.setOnSequenceFinished(() -> appels[0]++);

        controleur.onPrayerEnd("FAJR");

        assertEquals(0, appels[0]);
    }
}