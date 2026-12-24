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
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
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

    /** Durée d'affichage de chaque fond d'écran : 2 minutes. */
    private static final int ROTATION_MS = 2 * 60 * 1000;

    /** Clé de config : dossier des images à faire défiler ; vide = pas de défilement. */
    public static final String KEY_FOLDER = "c.background.folder";

    private int imageIndex;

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
        config.addListener(KEY_FOLDER, (key, value) -> SwingUtilities.invokeLater(this::apply));
        // javax.swing.Timer : le changement se fait dans le thread Swing.
        new javax.swing.Timer(ROTATION_MS, e -> {
            imageIndex++;
            apply();
        }).start();
    }

    /** @return le thème actuellement choisi (le thème par défaut si le nom est inconnu) */
    public Theme current() {
        return Themes.get(config.get(GeneralTab.KEY_THEME, GeneralTab.DEFAULT_THEME));
    }

    /** Charge l'image de fond, peint toute la fenêtre avec le thème choisi. Thread Swing. */
    public void apply() {
        BufferedImage image = nextImage();
        backgroundSink.accept(image);
        paint(root, current(), image != null);
        root.repaint();
    }

    /** L'image du dossier à son tour ; dossier vide : l'image choisie dans l'admin. */
    private BufferedImage nextImage() {
        List<Path> files = List.of();
        String folder = config.get(KEY_FOLDER, "").trim();
        if (!folder.isEmpty() && Files.isDirectory(Path.of(folder))) {
            try (Stream<Path> stream = Files.list(Path.of(folder))) {
                files = stream.sorted().toList();
            } catch (IOException e) {
                // dossier illisible : on garde l'image de l'admin
            }
        }
        for (int tried = 0; tried < files.size(); tried++) {
            int i = Math.floorMod(imageIndex, files.size());
            BufferedImage image = BackgroundImage.load(files.get(i).toString());
            if (image != null) {
                return image;
            }
            imageIndex++;   // fichier refusé (format ou taille) : on passe au suivant
        }
        return BackgroundImage.load(config.get(BackgroundImage.KEY_IMAGE, ""));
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