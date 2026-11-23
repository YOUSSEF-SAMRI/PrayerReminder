package com.tawkit.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class Pbkdf2AuthServiceTest {

    private static final char[] PASSWORD = "Secret-2026".toCharArray();

    private FakeConfig config;
    private MutableClock clock;
    private Pbkdf2AuthService auth;

    @BeforeEach
    void setUp() {
        config = new FakeConfig();
        clock = new MutableClock(Instant.parse("2026-11-23T10:00:00Z"));
        auth = new Pbkdf2AuthService(config, clock);
    }

    // ---------- Premier lancement et stockage ----------

    @Test
    void firstLaunchHasNoPassword() {
        assertFalse(auth.isPasswordSet());
        assertFalse(auth.isLoggedIn());
    }

    @Test
    void setPasswordStoresHashSaltIterationsAndSaves() {
        auth.setPassword(PASSWORD.clone());

        assertTrue(auth.isPasswordSet());
        assertFalse(config.values.get(Pbkdf2AuthService.KEY_HASH).isEmpty());
        assertFalse(config.values.get(Pbkdf2AuthService.KEY_SALT).isEmpty());
        assertEquals("120000", config.values.get(Pbkdf2AuthService.KEY_ITER));
        assertTrue(config.saveCount >= 1, "la config doit être écrite sur disque");
    }

    @Test
    void clearPasswordIsNeverStored() {
        auth.setPassword(PASSWORD.clone());

        for (String value : config.values.values()) {
            assertFalse(value.contains(new String(PASSWORD)),
                    "le mot de passe en clair ne doit apparaître dans aucune valeur");
        }
    }

    @Test
    void saltIs16BytesAndDiffersBetweenPasswords() {
        auth.setPassword(PASSWORD.clone());
        String salt1 = config.values.get(Pbkdf2AuthService.KEY_SALT);
        assertEquals(16, java.util.Base64.getDecoder().decode(salt1).length);

        auth.setPassword("Autre-mot-2026".toCharArray()); // connecté => autorisé
        String salt2 = config.values.get(Pbkdf2AuthService.KEY_SALT);
        assertNotEquals(salt1, salt2);
    }

    @Test
    void tooShortPasswordIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> auth.setPassword("court".toCharArray()));
        assertFalse(auth.isPasswordSet());
    }

    // ---------- Connexion ----------

    @Test
    void loginWithCorrectPasswordSucceeds() {
        auth.setPassword(PASSWORD.clone());
        auth.logout();

        assertTrue(auth.login(PASSWORD.clone()));
        assertTrue(auth.isLoggedIn());
    }

    @Test
    void loginWithWrongPasswordFails() {
        auth.setPassword(PASSWORD.clone());
        auth.logout();

        assertFalse(auth.login("mauvais-mot-de-passe".toCharArray()));
        assertFalse(auth.isLoggedIn());
    }

    @Test
    void loginFailsWhenNoPasswordIsSet() {
        assertFalse(auth.login(PASSWORD.clone()));
    }

    @Test
    void logoutEndsTheSession() {
        auth.setPassword(PASSWORD.clone());
        assertTrue(auth.isLoggedIn());

        auth.logout();
        assertFalse(auth.isLoggedIn());
    }

    // ---------- Changement de mot de passe ----------

    @Test
    void changingPasswordRequiresBeingLoggedIn() {
        auth.setPassword(PASSWORD.clone());
        auth.logout();

        assertThrows(IllegalStateException.class,
                () -> auth.setPassword("Nouveau-2026".toCharArray()));
        assertTrue(auth.login(PASSWORD.clone()), "l'ancien mot de passe reste valable");
    }

    @Test
    void afterChangeOldPasswordNoLongerWorks() {
        auth.setPassword(PASSWORD.clone());
        auth.setPassword("Nouveau-2026".toCharArray()); // connecté => autorisé
        auth.logout();

        assertFalse(auth.login(PASSWORD.clone()));
        assertTrue(auth.login("Nouveau-2026".toCharArray()));
    }

    // ---------- Verrouillage ----------

    @Test
    void fiveFailuresLockForFiveMinutes() {
        auth.setPassword(PASSWORD.clone());
        auth.logout();

        for (int i = 0; i < 4; i++) {
            assertFalse(auth.login("faux-faux-faux".toCharArray()));
            assertFalse(auth.isLocked(), "pas encore verrouillé après " + (i + 1) + " échecs");
        }
        assertFalse(auth.login("faux-faux-faux".toCharArray()));

        assertTrue(auth.isLocked());
        assertTrue(auth.lockRemainingSeconds() > 0);
        assertTrue(auth.lockRemainingSeconds() <= 300);
    }

    @Test
    void correctPasswordIsRefusedWhileLocked() {
        auth.setPassword(PASSWORD.clone());
        auth.logout();
        lockAccount();

        assertFalse(auth.login(PASSWORD.clone()), "même le bon mot de passe est refusé");
        assertFalse(auth.isLoggedIn());
    }

    @Test
    void lockExpiresAfterFiveMinutes() {
        auth.setPassword(PASSWORD.clone());
        auth.logout();
        lockAccount();

        clock.advance(Duration.ofMinutes(5).plusSeconds(1));

        assertFalse(auth.isLocked());
        assertEquals(0, auth.lockRemainingSeconds());
        assertTrue(auth.login(PASSWORD.clone()));
    }

    @Test
    void successfulLoginResetsFailureCounter() {
        auth.setPassword(PASSWORD.clone());
        auth.logout();

        for (int i = 0; i < 4; i++) {
            auth.login("faux-faux-faux".toCharArray());
        }
        assertTrue(auth.login(PASSWORD.clone())); // remet le compteur à 0
        auth.logout();

        for (int i = 0; i < 4; i++) {
            auth.login("faux-faux-faux".toCharArray());
        }
        assertFalse(auth.isLocked(), "4 échecs après une réussite ne verrouillent pas");
    }

    // ---------- Inactivité ----------

    @Test
    void sessionExpiresAfterFiveMinutesOfInactivity() {
        auth.setPassword(PASSWORD.clone());
        assertTrue(auth.isLoggedIn());

        clock.advance(Duration.ofMinutes(5).plusSeconds(1));

        assertFalse(auth.isLoggedIn());
    }

    @Test
    void touchPostponesExpiration() {
        auth.setPassword(PASSWORD.clone());

        clock.advance(Duration.ofMinutes(4));
        auth.touch();
        clock.advance(Duration.ofMinutes(4));

        assertTrue(auth.isLoggedIn(), "8 min au total, mais 4 min depuis le dernier touch");
    }

    @Test
    void touchDoesNothingWhenLoggedOut() {
        auth.setPassword(PASSWORD.clone());
        auth.logout();

        auth.touch();
        assertFalse(auth.isLoggedIn());
    }

    // ---------- Outils de test ----------

    private void lockAccount() {
        for (int i = 0; i < Pbkdf2AuthService.MAX_FAILURES; i++) {
            auth.login("faux-faux-faux".toCharArray());
        }
        assertTrue(auth.isLocked());
    }

    /** ConfigService en mémoire : pas de fichier, et on peut inspecter les valeurs. */
    private static class FakeConfig implements ConfigService {
        final Map<String, String> values = new HashMap<>();
        int saveCount = 0;

        @Override
        public String get(String key, String defaultValue) {
            return values.getOrDefault(key, defaultValue);
        }

        @Override
        public int getInt(String key, int defaultValue) {
            try {
                return Integer.parseInt(values.get(key));
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }

        @Override
        public void set(String key, String value) {
            values.put(key, value);
        }

        @Override
        public void save() {
            saveCount++;
        }

        @Override
        public void addListener(String prefix, ConfigListener listener) {
            // inutile pour ces tests
        }
    }

    /** Horloge qu'on avance à la main, pour tester 5 minutes en quelques millisecondes. */
    private static class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant start) {
            this.now = start;
        }

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}