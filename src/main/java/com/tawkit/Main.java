package com.tawkit;

import com.tawkit.core.MainWindow;

import javax.swing.SwingUtilities;

/**
 * Point d'entrée de l'application Tawkit.
 *
 * <p>Cette classe ne contient que la méthode {@code main}. Elle démarre
 * l'interface graphique et ne fait rien d'autre.</p>
 */
public class Main {

    /**
     * Lance l'application.
     *
     * <p>La fenêtre est créée dans le thread d'affichage de Swing
     * (Event Dispatch Thread) grâce à {@link SwingUtilities#invokeLater(Runnable)}.
     * Toute création ou modification de composants graphiques doit se faire
     * dans ce thread, sinon l'affichage peut se figer ou être incohérent.</p>
     *
     * @param args arguments de la ligne de commande (non utilisés)
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainWindow().setVisible(true));
    }
}