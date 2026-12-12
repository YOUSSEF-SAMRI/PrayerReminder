package com.tawkit.a.ui;

import com.tawkit.a.model.Phase;
import com.tawkit.a.model.PhaseState;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import javax.swing.JPanel;

/**
 * Écran noir pendant la prière. Un clic le ferme : on retient lequel, sinon il se
 * rouvrirait au tick suivant (la phase est encore BLACKOUT). Thread Swing uniquement.
 */
public final class BlackoutOverlay {

    private final JPanel zone;
    private final Consumer<PhaseState> onDismiss;
    private final JPanel panel = new JPanel();
    private boolean open;
    private PhaseState current;
    private String dismissedKey;

    /** @param onDismiss appelé une fois quand l'écran est fermé par un clic */
    public BlackoutOverlay(JPanel zone, Consumer<PhaseState> onDismiss) {
        this.zone = zone;
        this.onDismiss = onDismiss;
        panel.setBackground(Color.BLACK);
        panel.setOpaque(true);
        panel.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dismiss();
            }
        });
    }

    public void update(PhaseState state) {
        boolean show = state.phase() == Phase.BLACKOUT && !keyOf(state).equals(dismissedKey);
        if (show) {
            current = state;
            open();
        } else {
            close();
        }
    }

    private void dismiss() {
        if (!open || current == null) {
            return;
        }
        PhaseState closed = current;
        dismissedKey = keyOf(closed);
        close();
        onDismiss.accept(closed);
    }

    private void open() {
        if (!open) {
            zone.removeAll();
            zone.setLayout(new BorderLayout());
            zone.add(panel, BorderLayout.CENTER);
            open = true;
        }
        zone.setVisible(true);
        zone.revalidate();
    }

    private void close() {
        if (open) {                 // on ne touche au calque que s'il nous appartient
            zone.setVisible(false);
            zone.removeAll();
            open = false;
        }
    }

    private static String keyOf(PhaseState s) {
        return s.prayer().name() + "|" + s.start().toInstant();
    }
}