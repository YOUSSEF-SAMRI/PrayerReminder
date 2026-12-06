package com.tawkit.core;

import java.util.Map;

/**
 * Configuration dont on peut lire l'ensemble des réglages et les remplacer d'un coup
 * (tâche C11 : export, import, réinitialisation d'usine).
 *
 * <p>Interface à part pour ne pas modifier {@link ConfigService}, que tous les modules
 * (et leurs tests) implémentent ou utilisent déjà.
 */
public interface TransferableConfig extends ConfigService {

    /** @return une copie de tous les réglages actuels (clé -> valeur) */
    Map<String, String> snapshot();

    /**
     * Remplace tous les réglages par ceux donnés : les clés absentes de {@code values} sont
     * supprimées, les autres écrites. Les écouteurs sont prévenus pour chaque clé changée ;
     * pour une clé supprimée, la nouvelle valeur transmise est {@code null}.
     *
     * <p>Ne sauvegarde pas sur disque : appeler {@link #save()} ensuite.
     */
    void replaceAll(Map<String, String> values);
}