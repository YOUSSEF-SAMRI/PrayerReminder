package com.tawkit.core;

public interface ConfigService {

    /** Retourne la valeur, ou defaultValue si la clé n'existe pas. */
    String get(String key, String defaultValue);

    /** Retourne la valeur en entier, ou defaultValue si absente ou invalide. */
    int getInt(String key, int defaultValue);

    /** Modifie la valeur en mémoire et notifie les listeners. */
    void set(String key, String value);

    /** Écrit la configuration sur disque (écriture atomique). */
    void save();

    /** Écoute tous les changements des clés commençant par prefix ("a.", "c.theme"...). */
    void addListener(String prefix, ConfigListener listener);
}