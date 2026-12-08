package com.tawkit.core;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/**
 * Service météo (tâche C9) : prévisions sur 7 jours, mises à jour au démarrage, à chaque
 * changement de jour et quand l'admin change le lieu, avec cache local.
 *
 * <p><b>Règle du cahier des charges :</b> sans Internet, le dernier cache s'affiche et aucune
 * erreur n'est visible. Ce service ne lève donc jamais d'exception ; un échec est seulement
 * signalé à {@code warnings} (la console, pas l'écran). Les mises à jour se font sur un autre
 * thread que celui de l'affichage ({@code executor}) : une connexion lente ne fige rien.
 *
 * <p>Le lieu vient de {@code c.weather.lat} et {@code c.weather.lon} (Fès par défaut).
 * Une valeur absente, illisible ou hors limites est remplacée par la valeur par défaut.
 *
 * <p><b>Thread :</b> les écouteurs ({@link #addChangeListener}) sont appelés depuis le thread
 * de mise à jour ; un écran doit repasser par {@code SwingUtilities.invokeLater}.
 */
public class WeatherService {

    static final String KEY_LAT = "c.weather.lat";
    static final String KEY_LON = "c.weather.lon";
    /** Fès. */
    static final double DEFAULT_LAT = 34.0331;
    static final double DEFAULT_LON = -5.0003;

    private final ConfigService config;
    private final WeatherClient client;
    private final WeatherCache cache;
    private final Executor executor;
    private final Consumer<String> warnings;
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    private volatile Forecast forecast = Forecast.EMPTY;

    /**
     * @param bus      bus d'événements : on se met à jour à chaque {@code DAY_CHANGED}
     * @param executor exécute les mises à jour (un thread à part en production)
     * @param warnings reçoit un message lisible quand une mise à jour échoue
     */
    public WeatherService(EventBus bus, ConfigService config, WeatherClient client,
                          WeatherCache cache, Executor executor, Consumer<String> warnings) {
        this.config = config;
        this.client = client;
        this.cache = cache;
        this.executor = executor;
        this.warnings = warnings;
        bus.subscribe(EventType.DAY_CHANGED, e -> refreshAsync());
        // Nouveau lieu enregistré dans l'admin : prévisions mises à jour sans redémarrer.
        config.addListener("c.weather.", (key, value) -> refreshAsync());
    }

    /** @return la prévision actuelle (jamais {@code null}) */
    public Forecast current() {
        return forecast;
    }

    /** Appelle {@code listener} à chaque nouvelle prévision (thread de mise à jour). */
    public void addChangeListener(Runnable listener) {
        listeners.add(listener);
    }

    /** Affiche le cache tout de suite (sans réseau), puis lance une mise à jour. */
    public void start() {
        loadFromCache();
        refreshAsync();
    }

    /** Lance une mise à jour sans attendre. */
    public void refreshAsync() {
        executor.execute(this::refresh);
    }

    /** Met à jour depuis Internet ; en cas d'échec, garde ou recharge le cache. Ne lève rien. */
    void refresh() {
        try {
            String json = client.fetch(coordinate(KEY_LAT, DEFAULT_LAT, 90), coordinate(KEY_LON, DEFAULT_LON, 180));
            List<WeatherDay> days = WeatherParser.parse(json);   // refuse une réponse invalide
            try {
                cache.save(json);
            } catch (IOException e) {
                warnings.accept("Météo : cache non enregistré : " + e.getMessage());
            }
            update(new Forecast(days, false));
            return;
        } catch (IOException | IllegalArgumentException e) {
            warnings.accept("Météo : mise à jour impossible : " + e.getMessage());
        }
        // Échec : on ne montre rien d'inquiétant, on garde ce qu'on a (ou le cache).
        Forecast shown = forecast;
        if (shown.days().isEmpty()) {
            loadFromCache();
        } else if (!shown.fromCache()) {
            update(new Forecast(shown.days(), true));
        }
    }

    private void loadFromCache() {
        Optional<String> json = cache.load();
        if (json.isEmpty()) {
            return;
        }
        try {
            update(new Forecast(WeatherParser.parse(json.get()), true));
        } catch (IllegalArgumentException e) {
            warnings.accept("Météo : cache illisible : " + e.getMessage());
        }
    }

    private void update(Forecast next) {
        forecast = next;
        listeners.forEach(Runnable::run);
    }

    /** Lit une coordonnée de la config ; la valeur par défaut si absente, illisible ou hors limites. */
    private double coordinate(String key, double defaultValue, double limit) {
        try {
            double value = Double.parseDouble(config.get(key, "").trim());
            return Math.abs(value) <= limit ? value : defaultValue;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}