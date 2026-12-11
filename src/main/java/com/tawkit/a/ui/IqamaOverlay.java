package com.tawkit.a.ui;

import com.tawkit.a.model.Phase;
import com.tawkit.a.model.PhaseState;
import com.tawkit.a.model.Prayer;
import com.tawkit.a.service.CountdownFormatter;
import com.tawkit.core.I18n;
import java.awt.BorderLayout;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.function.Function;
import javax.swing.JPanel;

/** Affiche ou cache l'écran d'iqama dans le calque plein écran. Thread Swing uniquement. */
public final class IqamaOverlay {

    private final JPanel zone;
    private final I18n i18n;
    private final Function<Prayer, String> customMessage;
    private final IqamaPanel panel = new IqamaPanel();
    private boolean open;

    /**
     * @param customMessage donne le message personnalisé d'une prière (null ou vide = texte
     *                      traduit par défaut) ; permet un message propre au vendredi
     */
    public IqamaOverlay(JPanel zone, I18n i18n, Function<Prayer, String> customMessage) {
        this.zone = zone;
        this.i18n = i18n;
        this.customMessage = customMessage;
    }

    public void update(PhaseState state, ZonedDateTime now) {
        if (state.phase() == Phase.ADHAN_TO_IQAMA) {
            open();
            panel.showCountdown(i18n.t(state.prayer().i18nKey()),
                    i18n.t("a.iqama.countdown.title"),
                    CountdownFormatter.format(Duration.between(now, state.end())));
        } else if (state.phase() == Phase.IQAMA_MESSAGE) {
            open();
            panel.showMessage(i18n.t(state.prayer().i18nKey()), message(state.prayer()));
        } else {
            close();            // IDLE (et BLACKOUT, géré par BlackoutOverlay)
        }
    }

    /** À appeler quand la langue change : remet l'orientation du calque. */
    public void refresh() {
        if (open) {
            zone.applyComponentOrientation(i18n.orientation());
        }
    }

    private String message(Prayer prayer) {
        String custom = customMessage.apply(prayer);
        return (custom == null || custom.isBlank()) ? i18n.t("a.iqama.message.default") : custom;
    }

    private void open() {
        if (!open) {
            zone.removeAll();
            zone.setLayout(new BorderLayout());
            zone.add(panel, BorderLayout.CENTER);
            zone.applyComponentOrientation(i18n.orientation());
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
}