package com.tawkit.b.adhkar;

import com.tawkit.core.ConfigListener;
import com.tawkit.core.ConfigService;

import java.util.HashMap;
import java.util.Map;

/** Fausse configuration de test : un simple dictionnaire en mémoire. */
class MapConfig implements ConfigService {

    private final Map<String, String> values = new HashMap<>();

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
        // rien à écrire : tout reste en mémoire
    }

    @Override
    public void addListener(String prefix, ConfigListener listener) {
        // inutile pour ces tests
    }
}