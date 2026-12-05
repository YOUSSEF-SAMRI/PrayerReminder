package com.tawkit.core;

import java.util.HashMap;
import java.util.Map;

/** ConfigService en mémoire pour les tests : pas de fichier, valeurs inspectables. */
class InMemoryConfig implements ConfigService {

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