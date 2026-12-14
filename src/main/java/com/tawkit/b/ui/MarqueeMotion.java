package com.tawkit.b.ui;

/**
 * Calculs du défilement. La position ne dépend que du TEMPS ÉCOULÉ (jamais du nombre d'images affichées) :
 * si l'ordinateur ralentit un instant, le texte rattrape sa place au lieu de saccader ou de prendre du retard.
 */
public final class MarqueeMotion {

    public static final int MIN_SPEED = 10;
    public static final int MAX_SPEED = 500;

    private MarqueeMotion() {
        // classe utilitaire
    }

    /** Vrai si le premier caractère « fort » est arabe ou hébreu : le message se lit alors de droite à gauche. */
    public static boolean isRightToLeft(String text) {
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            byte direction = Character.getDirectionality(cp);
            if (direction == Character.DIRECTIONALITY_RIGHT_TO_LEFT
                    || direction == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC) {
                return true;
            }
            if (direction == Character.DIRECTIONALITY_LEFT_TO_RIGHT) {
                return false;
            }
            i += Character.charCount(cp);
        }
        return false;
    }

    /**
     * Position du bord gauche du texte, en pixels. Un texte de droite à gauche (arabe) entre par la gauche
     * et avance vers la droite, pour que le début du message apparaisse en premier. Un texte de gauche à droite
     * entre par la droite et avance vers la gauche.
     */
    public static double leftEdge(boolean rightToLeft, double textWidth, double viewWidth,
                                  double pixelsPerSecond, double elapsedSeconds) {
        double travelled = pixelsPerSecond * elapsedSeconds;
        return rightToLeft ? -textWidth + travelled : viewWidth - travelled;
    }

    /** Vrai quand le texte est entièrement sorti de la zone. */
    public static boolean isFinished(boolean rightToLeft, double textWidth, double viewWidth,
                                     double pixelsPerSecond, double elapsedSeconds) {
        double left = leftEdge(rightToLeft, textWidth, viewWidth, pixelsPerSecond, elapsedSeconds);
        return rightToLeft ? left >= viewWidth : left + textWidth <= 0;
    }

    /** Durée de la traversée complète, en secondes. */
    public static double durationSeconds(double textWidth, double viewWidth, double pixelsPerSecond) {
        return (textWidth + viewWidth) / pixelsPerSecond;
    }

    /** Ramène la vitesse réglée par l'admin dans les limites permises. */
    public static int clampSpeed(int speed) {
        return Math.max(MIN_SPEED, Math.min(MAX_SPEED, speed));
    }
}