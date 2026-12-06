package com.tawkit.core;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.image.BufferedImage;

/**
 * Fenêtre principale de l'application Tawkit.
 *
 * <p>Elle découpe l'écran en zones réservées, chacune étant remplie par un
 * module différent :</p>
 * <ul>
 *   <li>{@code headerZone} : en-tête (nom, horloge, dates), module C ;</li>
 *   <li>{@code tableZone} : tableau des prières et compte à rebours, module A ;</li>
 *   <li>{@code bannerZone} : bandeau de textes religieux, module B ;</li>
 *   <li>{@code overlayZone} : calque plein écran (iqama, adhkar, écran noir).</li>
 * </ul>
 *
 * <p>Le fond de la fenêtre est un {@link BackgroundPanel} : couleur du thème, ou image
 * de fond choisie par l'admin (voir {@link #setBackgroundImage}).</p>
 *
 * <p>Pour l'instant, les zones ne contiennent qu'une étiquette. Chaque module
 * les remplira avec son propre contenu via les accesseurs publics.</p>
 */
public class MainWindow extends JFrame {

    /** Hauteur de la zone d'en-tête, en pixels (nom, grande horloge et deux dates). */
    private static final int HEADER_HEIGHT = 170;

    /** Hauteur de la zone du bandeau de texte, en pixels. */
    private static final int BANNER_HEIGHT = 120;

    /** Espace entre les zones et autour de la fenêtre, en pixels. */
    private static final int GAP = 8;

    /** Fond de la fenêtre : contient les trois zones. */
    private final BackgroundPanel background = new BackgroundPanel(new BorderLayout(GAP, GAP));

    /** Zone d'en-tête (module C). */
    private final JPanel headerZone = createZone("En-tête (module C)");

    /** Zone du tableau des prières et du compte à rebours (module A). */
    private final JPanel tableZone = createZone("Tableau des prières (module A)");

    /** Zone du bandeau de texte (module B). */
    private final JPanel bannerZone = createZone("Bandeau de texte (module B)");

    /**
     * Calque plein écran, posé au-dessus de tout le contenu.
     * Il sert à l'iqama, aux adhkar et à l'écran noir. Un seul calque
     * doit être visible à la fois (priorité : écran noir, iqama, adhkar).
     */
    private final JPanel overlayZone = new JPanel(new BorderLayout());

    /**
     * Construit la fenêtre : titre, taille, position, disposition des zones
     * et calque plein écran (caché au départ).
     */
    public MainWindow() {
        super("Tawkit");

        // Fermer la fenêtre arrête tout le programme.
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 720);
        // Centre la fenêtre sur l'écran.
        setLocationRelativeTo(null);

        // Conteneur principal : en-tête en haut, tableau au centre, bandeau en bas.
        background.setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));

        // Seule la hauteur compte : BorderLayout étire les zones sur toute la largeur.
        headerZone.setPreferredSize(new Dimension(0, HEADER_HEIGHT));
        bannerZone.setPreferredSize(new Dimension(0, BANNER_HEIGHT));

        background.add(headerZone, BorderLayout.NORTH);
        // La zone du centre prend tout l'espace restant.
        background.add(tableZone, BorderLayout.CENTER);
        background.add(bannerZone, BorderLayout.SOUTH);
        setContentPane(background);

        // Le calque est un GlassPane : une couche posée par-dessus tout le contenu.
        // Il est opaque pour masquer ce qu'il y a dessous, et caché par défaut.
        overlayZone.setOpaque(true);
        overlayZone.setVisible(false);
        setGlassPane(overlayZone);
    }

    /**
     * Crée une zone temporaire : un panneau avec une bordure grise et une
     * étiquette centrée. Elle sera remplacée par le vrai contenu du module.
     *
     * @param name texte affiché dans la zone
     * @return le panneau créé
     */
    private static JPanel createZone(String name) {
        // GridBagLayout centre automatiquement un composant unique.
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        panel.add(new JLabel(name));
        return panel;
    }

    /**
     * Change l'image de fond de la fenêtre.
     *
     * @param image la nouvelle image, ou {@code null} pour revenir à la couleur du thème
     */
    public void setBackgroundImage(BufferedImage image) {
        background.setImage(image);
    }

    /** @return la zone d'en-tête (module C) */
    public JPanel getHeaderZone() {
        return headerZone;
    }

    /** @return la zone du tableau des prières (module A) */
    public JPanel getTableZone() {
        return tableZone;
    }

    /** @return la zone du bandeau de texte (module B) */
    public JPanel getBannerZone() {
        return bannerZone;
    }

    /** @return le calque plein écran (iqama, adhkar, écran noir) */
    public JPanel getOverlayZone() {
        return overlayZone;
    }
}