package com.tawkit.core;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.LineBorder;
import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/**
 * Applique le thème et le fond d'écran à l'écran principal (tâche C7), à chaud.
 *
 * <p>Le thème est lu dans {@code c.theme}, l'image de fond dans {@code c.background.image}.
 * Dès que l'admin enregistre l'un des deux, {@link ConfigService} prévient ce service, qui
 * repeint toute la fenêtre sans redémarrage.
 *
 * <p>Quand une image de fond est active, les panneaux deviennent transparents pour la
 * laisser voir ; sans image, ils reprennent la couleur du thème.
 *
 * <p><b>Pour les autres modules :</b> les composants ajoutés à l'écran après un appel à
 * {@link #apply()} gardent leurs couleurs d'origine jusqu'au prochain changement de thème.
 * Après avoir rempli une zone, appeler {@code apply()} (ou lire {@link #current()} pour
 * se colorer soi-même).
 */
public class ThemeService {

    private final ConfigService config;
    private final Container root;
    private final Consumer<BufferedImage> backgroundSink;

    /** Version sans image de fond (utile aux tests). */
    public ThemeService(ConfigService config, Container root) {
        this(config, root, image -> { });
    }

    /**
     * @param config         réglages ({@code c.theme}, {@code c.background.image})
     * @param root           racine à peindre, en général le contenu de la fenêtre principale
     * @param backgroundSink reçoit l'image de fond à afficher, ou {@code null} s'il n'y en a pas
     */
    public ThemeService(ConfigService config, Container root, Consumer<BufferedImage> backgroundSink) {
        this.config = config;
        this.root = root;
        this.backgroundSink = backgroundSink;
        // La notification peut arriver depuis n'importe quel thread : on repasse par Swing.
        config.addListener(GeneralTab.KEY_THEME, (key, value) -> SwingUtilities.invokeLater(this::apply));
        config.addListener(BackgroundImage.KEY_IMAGE, (key, value) -> SwingUtilities.invokeLater(this::apply));
    }

    /** @return le thème actuellement choisi (le thème par défaut si le nom est inconnu) */
    public Theme current() {
        return Themes.get(config.get(GeneralTab.KEY_THEME, GeneralTab.DEFAULT_THEME));
    }

    /** Charge l'image de fond, peint toute la fenêtre avec le thème choisi. Thread Swing. */
    public void apply() {
        BufferedImage image = BackgroundImage.load(config.get(BackgroundImage.KEY_IMAGE, ""));
        backgroundSink.accept(image);
        paint(root, current(), image != null);
        root.repaint();
    }

    /** Peint un composant puis, en descendant, tous ses enfants. */
    static void paint(Component component, Theme theme, boolean imageActive) {
        if (component instanceof JPanel panel) {
            panel.setBackground(theme.background());
            panel.setForeground(theme.foreground());   // hérité par le bandeau arabe et les messages défilants
            if (!(panel instanceof BackgroundPanel)) {
                panel.setOpaque(!imageActive);   // transparent : l'image de fond se voit
            }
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
                paint(child, theme, imageActive);
            }
        }
    }
}