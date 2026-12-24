package com.tawkit.a.ui;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.a.model.Phase;
import com.tawkit.a.model.PhaseState;
import com.tawkit.a.model.Prayer;
import com.tawkit.core.AppClock;
import java.awt.Component;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JPanel;
import org.junit.jupiter.api.Test;

class BlackoutOverlayTest {

    private static final LocalDate D = LocalDate.of(2026, 12, 8);

    private ZonedDateTime at(int h, int min, int s) {
        return ZonedDateTime.of(D, LocalTime.of(h, min, s), AppClock.ZONE);
    }

    private PhaseState blackout(Prayer p, int h) {
        return new PhaseState(Phase.BLACKOUT, p, at(h, 15, 30), at(h, 25, 30));
    }

    private void click(JPanel zone) {
        Component screen = zone.getComponent(0);
        screen.dispatchEvent(new MouseEvent(screen, MouseEvent.MOUSE_PRESSED,
                System.currentTimeMillis(), 0, 5, 5, 1, false));
    }

    @Test
    void theScreenIsShownDuringTheBlackoutAndHiddenAfter() {
        JPanel zone = new JPanel();
        BlackoutOverlay overlay = new BlackoutOverlay(zone, s -> { });

        overlay.update(blackout(Prayer.DHUHR, 13));
        assertTrue(zone.isVisible());
        assertEquals(1, zone.getComponentCount());

        overlay.update(PhaseState.idle());
        assertFalse(zone.isVisible());
        assertEquals(0, zone.getComponentCount());
    }

    @Test
    void aClickClosesTheScreenAndNotifiesOnce() {
        JPanel zone = new JPanel();
        List<PhaseState> dismissed = new ArrayList<>();
        BlackoutOverlay overlay = new BlackoutOverlay(zone, dismissed::add);
        PhaseState state = blackout(Prayer.DHUHR, 13);
        overlay.update(state);

        click(zone);

        assertFalse(zone.isVisible());
        assertEquals(List.of(state), dismissed);
    }

    @Test
    void aDismissedScreenDoesNotReopenAtTheNextTick() {
        JPanel zone = new JPanel();
        BlackoutOverlay overlay = new BlackoutOverlay(zone, s -> { });
        PhaseState state = blackout(Prayer.DHUHR, 13);
        overlay.update(state);
        click(zone);

        overlay.update(state);
        overlay.update(state);

        assertFalse(zone.isVisible());
    }

    @Test
    void theNextPrayersBlackoutIsShownAgain() {
        JPanel zone = new JPanel();
        BlackoutOverlay overlay = new BlackoutOverlay(zone, s -> { });
        overlay.update(blackout(Prayer.DHUHR, 13));
        click(zone);

        overlay.update(blackout(Prayer.ASR, 16));

        assertTrue(zone.isVisible());
    }

    @Test
    void itNeverTouchesAZoneItDoesNotOwn() {
        JPanel zone = new JPanel();
        zone.add(new JLabel("écran de quelqu'un d'autre"));
        zone.setVisible(true);
        BlackoutOverlay overlay = new BlackoutOverlay(zone, s -> { });

        overlay.update(PhaseState.idle());

        assertTrue(zone.isVisible());
        assertEquals(1, zone.getComponentCount());
    }
}