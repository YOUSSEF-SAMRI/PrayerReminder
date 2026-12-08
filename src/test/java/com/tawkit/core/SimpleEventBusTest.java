package com.tawkit.core;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.awt.EventQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class SimpleEventBusTest {

    private final SimpleEventBus bus = new SimpleEventBus();

    @AfterEach
    void tearDown() {
        bus.shutdown();
    }

    @Test
    void abonneRecoitLEvenement() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Event> recu = new AtomicReference<>();
        bus.subscribe(EventType.PRAYER_TIME, e -> { recu.set(e); latch.countDown(); });

        bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "DHUHR"));

        assertTrue(latch.await(2, TimeUnit.SECONDS));
        assertEquals("DHUHR", recu.get().prayer());
    }

    @Test
    void autreTypeNEstPasRecu() throws Exception {
        AtomicBoolean recu = new AtomicBoolean(false);
        bus.subscribe(EventType.IQAMA, e -> recu.set(true));

        CountDownLatch fin = new CountDownLatch(1);
        bus.subscribe(EventType.PRAYER_TIME, e -> fin.countDown());
        bus.publish(Event.ofPrayer(EventType.PRAYER_TIME, "ASR"));

        assertTrue(fin.await(2, TimeUnit.SECONDS));
        assertFalse(recu.get());
    }

    @Test
    void handlerPasSurLeThreadSwing() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicBoolean surEdt = new AtomicBoolean(true);
        bus.subscribe(EventType.MIDNIGHT, e -> {
            surEdt.set(EventQueue.isDispatchThread());
            latch.countDown();
        });

        bus.publish(Event.of(EventType.MIDNIGHT));

        assertTrue(latch.await(2, TimeUnit.SECONDS));
        assertFalse(surEdt.get());
    }

    @Test
    void handlerEnErreurNeBloquePasLesAutres() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        bus.subscribe(EventType.IQAMA, e -> { throw new RuntimeException("test"); });
        bus.subscribe(EventType.IQAMA, e -> latch.countDown());

        bus.publish(Event.ofPrayer(EventType.IQAMA, "FAJR"));

        assertTrue(latch.await(2, TimeUnit.SECONDS));
    }
}