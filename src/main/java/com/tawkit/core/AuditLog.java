package com.tawkit.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Journal des modifications (tâche C4) : une ligne par action dans {@code audit.log}.
 *
 * <p>Format : {@code 2026-12-05 14:30:12 | SET | c.theme}. L'heure est celle de
 * {@link AppClock} (heure légale du Maroc), pas celle du fuseau du système.
 *
 * <p><b>Règle de sécurité :</b> on journalise la <i>clé</i> modifiée, jamais sa
 * <i>valeur</i>. Cette classe n'a d'ailleurs aucune méthode qui accepte une valeur,
 * donc un secret (mot de passe, hash) ne peut pas y arriver par erreur.
 *
 * <p>Le fichier est ouvert en ajout (jamais réécrit) en UTF-8. Les retours à la ligne et
 * le séparateur {@code |} sont remplacés par des espaces : on ne peut pas fabriquer
 * de fausses lignes dans le journal.
 */
public class AuditLog {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Path file;
    private final Clock clock;

    /** Crée un journal qui écrit dans {@code file}, avec l'horloge officielle de l'application. */
    public AuditLog(Path file) {
        this(file, AppClock.system());
    }

    /** Constructeur pour les tests (horloge fixe). */
    AuditLog(Path file, Clock clock) {
        this.file = file.toAbsolutePath();
        this.clock = clock;
    }

    /**
     * Ajoute une ligne au journal.
     *
     * @param action nom de l'action ({@code SET}, {@code LOGIN_OK}, {@code LOGIN_FAIL}...)
     * @param key    clé de configuration concernée, ou {@code null} si aucune
     */
    public synchronized void log(String action, String key) {
        String line = LocalDateTime.now(clock).format(FORMAT)
                + " | " + clean(action) + " | " + clean(key) + System.lineSeparator();
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, line, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            // Un journal en panne ne doit jamais bloquer l'application.
            System.err.println("Audit: écriture impossible dans " + file.getFileName());
        }
    }

    /** Neutralise tout ce qui permettrait de casser le format d'une ligne. */
    static String clean(String s) {
        if (s == null || s.isBlank()) return "-";
        return s.replaceAll("[\\r\\n|]", " ").trim();
    }
}