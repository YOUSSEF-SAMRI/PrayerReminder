package com.tawkit.core;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.LineBorder;
import java.awt.Component;
import java.awt.Container;

/**
 * Applique le thème choisi à l'écran principal (tâche C7), à chaud.
 *
 * <p>Le thème est lu dans {@code c.theme}. Dès que l'admin enregistre un autre thème,
 * {@link ConfigService} prévient ce service, qui repeint toute la fenêtre sans redémarrage.
 *
 * <p><b>Pour les autres modules :</b> les composants ajoutés à l'écran après un appel à
 * {@link #apply()} gardent leurs couleurs d'origine jusqu'au prochain changement de thème.
 * Après avoir rempli une zone, appeler {@code apply()} (ou lire {@link #current()} pour
 * se colorer soi-même).
 */
public class ThemeService {

    private final ConfigService config;
    private final Container root;

    /**
     * @param config réglages ({@code c.theme})
     * @param root   racine à peindre, en général le contenu de la fenêtre principale
     */
    public ThemeService(ConfigService config, Container root) {
        this.config = config;
        this.root = root;
        // La notification peut arriver depuis n'importe quel thread : on repasse par Swing.
        config.addListener(GeneralTab.KEY_THEME, (key, value) -> SwingUtilities.invokeLater(this::apply));
    }

    /** @return le thème actuellement choisi (le thème par défaut si le nom est inconnu) */
    public Theme current() {
        return Themes.get(config.get(GeneralTab.KEY_THEME, GeneralTab.DEFAULT_THEME));
    }

    /** Peint toute la fenêtre avec le thème choisi. À appeler depuis le thread Swing. */
    public void apply() {
        paint(root, current());
        root.repaint();
    }

    /** Peint un composant puis, en descendant, tous ses enfants. */
    static void paint(Component component, Theme theme) {
        if (component instanceof JPanel panel) {
            panel.setBackground(theme.background());
        }
        if (component instanceof JLabel label) {
            label.setForeground(theme.foreground());
        }
        if (component instanceof JComponent jc && jc.getBorder() instanceof LineBorder line) {
            // On ne recolore que les bordures de zone : les marges invisibles restent intactes.
            jc.setBorder(BorderFactory.createLineBorder(theme.border(), line.getThickness()));
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                paint(child, theme);
            }
        }
    }
}