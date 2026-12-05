package com.tawkit.core;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;

/**
 * Implémentation de {@link AuthService} basée sur PBKDF2WithHmacSHA256 (tâche C3).
 *
 * <p><b>Stockage.</b> Le mot de passe n'est jamais écrit en clair, ni dans un fichier,
 * ni dans les journaux. Seuls trois réglages sont enregistrés via {@link ConfigService} :
 * <ul>
 *   <li>{@code c.auth.hash} : le hash dérivé (256 bits, Base64) ;</li>
 *   <li>{@code c.auth.salt} : le sel aléatoire de 16 octets (Base64) ;</li>
 *   <li>{@code c.auth.iterations} : le nombre d'itérations utilisé pour ce hash.</li>
 * </ul>
 * Comme le nombre d'itérations est stocké avec le hash, on pourra l'augmenter plus tard
 * sans invalider les mots de passe déjà enregistrés.
 *
 * <p><b>Règles métier (cahier des charges).</b>
 * <ul>
 *   <li>au moins 120 000 itérations, sel de 16 octets ;</li>
 *   <li>verrouillage de 5 minutes après 5 échecs de connexion ;</li>
 *   <li>déconnexion automatique après 5 minutes d'inactivité ;</li>
 *   <li>le changement obligatoire au premier lancement est appliqué par la fenêtre admin
 *       (C5), qui teste {@link #isPasswordSet()}.</li>
 * </ul>
 *
 * <p><b>Limites connues.</b> Le compteur d'échecs et le verrouillage sont gardés en mémoire :
 * un redémarrage de l'application les remet à zéro.
 *
 * <p><b>Concurrence.</b> Toutes les méthodes publiques sont {@code synchronized} : l'état
 * (échecs, verrouillage, dernière activité) peut être lu par l'interface et modifié par
 * un autre thread (minuteur d'inactivité, par exemple).
 */
public class Pbkdf2AuthService implements AuthService {

    /** Clé de config : hash du mot de passe (Base64). */
    static final String KEY_HASH = "c.auth.hash";
    /** Clé de config : sel aléatoire (Base64). */
    static final String KEY_SALT = "c.auth.salt";
    /** Clé de config : nombre d'itérations PBKDF2 utilisé pour le hash enregistré. */
    static final String KEY_ITER = "c.auth.iterations";

    /** Nombre d'itérations pour les nouveaux mots de passe (minimum exigé : 120 000). */
    static final int ITERATIONS = 120_000;
    /** Taille du sel, en octets. */
    static final int SALT_BYTES = 16;
    /** Taille du hash dérivé, en bits. */
    static final int HASH_BITS = 256;
    /** Longueur minimale d'un nouveau mot de passe. */
    static final int MIN_LENGTH = 8;
    /** Nombre d'échecs consécutifs avant verrouillage. */
    static final int MAX_FAILURES = 5;
    /** Durée du verrouillage après {@link #MAX_FAILURES} échecs. */
    static final Duration LOCK_DURATION = Duration.ofMinutes(5);
    /** Inactivité maximale avant déconnexion automatique. */
    static final Duration IDLE_TIMEOUT = Duration.ofMinutes(5);

    private final ConfigService config;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    /** Nombre d'échecs de connexion consécutifs depuis la dernière réussite. */
    private int failures = 0;
    /** Instant de fin du verrouillage ({@link Instant#MIN} = jamais verrouillé). */
    private Instant lockedUntil = Instant.MIN;
    /** Instant de la dernière activité admin ; {@code null} = déconnecté. */
    private Instant lastActivity = null;

    /**
     * Crée le service avec l'horloge système.
     *
     * @param config service de configuration où sont stockés hash, sel et itérations
     */
    public Pbkdf2AuthService(ConfigService config) {
        this(config, Clock.systemUTC());
    }

    /**
     * Constructeur réservé aux tests : permet d'injecter une horloge simulée pour
     * vérifier le verrouillage et l'expiration sans attendre 5 minutes réelles.
     *
     * @param config service de configuration
     * @param clock  horloge utilisée pour tous les calculs de durée
     */
    Pbkdf2AuthService(ConfigService config, Clock clock) {
        this.config = config;
        this.clock = clock;
    }

    /** {@inheritDoc} Vrai si le hash et le sel sont présents dans la configuration. */
    @Override
    public synchronized boolean isPasswordSet() {
        return !config.get(KEY_HASH, "").isEmpty() && !config.get(KEY_SALT, "").isEmpty();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Génère un nouveau sel aléatoire, calcule le hash, puis écrit hash, sel et
     * itérations sur disque ({@link ConfigService#save()}). L'admin est ensuite
     * considéré comme connecté.
     *
     * @throws IllegalArgumentException si le mot de passe est nul ou plus court que
     *                                  {@link #MIN_LENGTH}
     * @throws IllegalStateException    si un mot de passe existe déjà et que l'admin
     *                                  n'est pas connecté (premier lancement : libre)
     */
    @Override
    public synchronized void setPassword(char[] newPassword) {
        if (newPassword == null || newPassword.length < MIN_LENGTH) {
            throw new IllegalArgumentException("Mot de passe trop court (min " + MIN_LENGTH + ")");
        }
        if (isPasswordSet() && !isLoggedIn()) {
            throw new IllegalStateException("Connexion admin requise");
        }
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        byte[] hash = derive(newPassword, salt, ITERATIONS);

        config.set(KEY_SALT, Base64.getEncoder().encodeToString(salt));
        config.set(KEY_HASH, Base64.getEncoder().encodeToString(hash));
        config.set(KEY_ITER, String.valueOf(ITERATIONS));
        config.save();

        Arrays.fill(hash, (byte) 0); // efface le hash de la mémoire après usage
        lastActivity = clock.instant();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Refuse immédiatement (sans calcul) si le mot de passe est nul, si aucun mot de
     * passe n'est défini ou si le verrouillage est actif. Sinon, recalcule le hash avec
     * le sel et les itérations stockés, puis compare en temps constant
     * ({@link MessageDigest#isEqual}) pour ne rien révéler par la durée de la comparaison.
     *
     * <p>Réussite : remet le compteur d'échecs à zéro et ouvre la session.
     * Échec : incrémente le compteur ; au {@link #MAX_FAILURES}-ième échec, verrouille
     * pour {@link #LOCK_DURATION} et remet le compteur à zéro.
     */
    @Override
    public synchronized boolean login(char[] password) {
        if (password == null || !isPasswordSet() || isLocked()) {
            return false;
        }
        byte[] salt = Base64.getDecoder().decode(config.get(KEY_SALT, ""));
        byte[] expected = Base64.getDecoder().decode(config.get(KEY_HASH, ""));
        int iterations = config.getInt(KEY_ITER, ITERATIONS);
        byte[] actual = derive(password, salt, iterations);

        boolean ok = MessageDigest.isEqual(expected, actual);
        Arrays.fill(actual, (byte) 0);

        if (ok) {
            failures = 0;
            lastActivity = clock.instant();
            return true;
        }
        failures++;
        if (failures >= MAX_FAILURES) {
            lockedUntil = clock.instant().plus(LOCK_DURATION);
            failures = 0;
        }
        return false;
    }

    /** {@inheritDoc} Termine la session immédiatement. */
    @Override
    public synchronized void logout() {
        lastActivity = null;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Si l'inactivité dépasse {@link #IDLE_TIMEOUT}, la session est fermée au passage
     * et la méthode renvoie {@code false}.
     */
    @Override
    public synchronized boolean isLoggedIn() {
        if (lastActivity == null) return false;
        if (Duration.between(lastActivity, clock.instant()).compareTo(IDLE_TIMEOUT) > 0) {
            lastActivity = null;
            return false;
        }
        return true;
    }

    /** {@inheritDoc} Sans effet si l'admin n'est pas connecté (ou déjà expiré). */
    @Override
    public synchronized void touch() {
        if (isLoggedIn()) lastActivity = clock.instant();
    }

    /** {@inheritDoc} */
    @Override
    public synchronized boolean isLocked() {
        return clock.instant().isBefore(lockedUntil);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Arrondi à la seconde supérieure, pour afficher « réessayez dans N s » :
     * 300 000 ms donnent 300 s, 299 001 ms donnent 300 s, 299 000 ms donnent 299 s.
     */
    @Override
    public synchronized long lockRemainingSeconds() {
        if (!isLocked()) return 0;
        long millis = Duration.between(clock.instant(), lockedUntil).toMillis();
        return (millis + 999) / 1000;
    }

    /**
     * Dérive un hash PBKDF2WithHmacSHA256 du mot de passe.
     *
     * <p>Le {@link PBEKeySpec} est effacé ({@code clearPassword}) dans tous les cas pour
     * ne pas laisser de copie du mot de passe en mémoire.
     *
     * @param password   mot de passe en clair (non modifié par cette méthode)
     * @param salt       sel de {@link #SALT_BYTES} octets
     * @param iterations nombre d'itérations PBKDF2
     * @return le hash de {@link #HASH_BITS} bits
     */
    private static byte[] derive(char[] password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, HASH_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 indisponible", e);
        } finally {
            spec.clearPassword();
        }
    }
}