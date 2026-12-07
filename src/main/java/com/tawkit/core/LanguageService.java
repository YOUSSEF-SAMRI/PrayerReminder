package com.tawkit.core;

import javax.swing.UIManager;
import java.awt.Component;

/**
 * Applique la langue à l'écran (tâche C10) : sens de lecture (droite à gauche pour l'arabe)
 * et textes des boutons des boîtes de dialogue (OK, Annuler, Oui, Non).
 *
 * <p>Se rejoue tout seul quand {@code c.lang} change, sans redémarrage. Les fenêtres créées
 * plus tard (comme la fenêtre admin) doivent appliquer {@link I18n#orientation()} elles-mêmes.
 *
 * <p>Limite connue : les boîtes de sélection de fichier ({@code JFileChooser}) gardent la
 * langue du système, car elles viennent de Java.
 */
public class LanguageService {

    private final I18n i18n;
    private final Component[] roots;

    /**
     * @param i18n  traductions
     * @param roots composants à orienter (en général la fenêtre principale)
     */
    public LanguageService(I18n i18n, Component... roots) {
        this.i18n = i18n;
        this.roots = roots;
        i18n.addChangeListener(this::apply);
    }

    /** Applique la langue active. À appeler depuis le thread Swing. */
    public void apply() {
        UIManager.put("OptionPane.okButtonText", i18n.t("ui.ok"));
        UIManager.put("OptionPane.cancelButtonText", i18n.t("ui.cancel"));
        UIManager.put("OptionPane.yesButtonText", i18n.t("ui.yes"));
        UIManager.put("OptionPane.noButtonText", i18n.t("ui.no"));
        for (Component root : roots) {
            root.applyComponentOrientation(i18n.orientation());
            root.revalidate();
            root.repaint();
        }
    }
}