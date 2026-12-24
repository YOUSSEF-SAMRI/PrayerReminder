package com.tawkit.a.ui;

import com.tawkit.a.model.Phase;
import com.tawkit.a.model.PhaseState;
import com.tawkit.a.model.Prayer;
import com.tawkit.core.I18n;
import java.awt.BorderLayout;
import java.util.function.Function;
import javax.swing.JPanel;

/** Affiche ou cache l'écran d'adhan dans le calque plein écran. Thread Swing uniquement. */
public final class AdhanOverlay {

    private final JPanel zone;
    private final I18n i18n;
    private final Function<Prayer, AdhanStyle> styles;
    private final AdhanPanel panel = new AdhanPanel();
    private PhaseState shown;

    public AdhanOverlay(JPanel zone, I18n i18n, Function<Prayer, AdhanStyle> styles) {
        this.zone = zone;
        this.i18n = i18n;
        this.styles = styles;
    }

    /** À appeler après les autres calques : ils ont alors déjà libéré la zone. */
    public void update(PhaseState state) {
        if (state.phase() != Phase.ADHAN) {
            close();
        } else if (!state.equals(shown) || panel.getParent() != zone) {
            open(state);
        }
    }

    /** Après un changement de langue ou de réglage : le texte sera réécrit. */
    public void refresh() {
        shown = null;
    }

    private void open(PhaseState state) {
        AdhanStyle style = styles.apply(state.prayer());
        String message = style.message().isEmpty() ? i18n.t("a.adhan.message.default") : style.message();
        panel.showAdhan(style, i18n.t("a.adhan.title"), i18n.t(state.prayer().i18nKey()), message);
        if (panel.getParent() != zone) {
            zone.removeAll();
            zone.setLayout(new BorderLayout());
            zone.add(panel, BorderLayout.CENTER);
        }
        zone.applyComponentOrientation(i18n.orientation());
        zone.setVisible(true);
        zone.revalidate();
        zone.repaint();
        shown = state;
    }

    private void close() {
        if (panel.getParent() == zone) {        // on ne ferme que NOTRE écran
            zone.setVisible(false);
            zone.removeAll();
        }
        shown = null;
    }
}