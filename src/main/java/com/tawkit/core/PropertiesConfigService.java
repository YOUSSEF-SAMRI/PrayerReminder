package com.tawkit.core;

import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

public class PropertiesConfigService implements TransferableConfig, AutoCloseable {

    public static final int SCHEMA_VERSION = 1;
    static final String SCHEMA_KEY = "core.schemaVersion";

    private record Entry(String prefix, ConfigListener listener) {}

    private final Path file;
    private final Path tmp;
    private final Path backup;
    private final Properties values = new Properties();
    private final Map<String, String> defaults = new ConcurrentHashMap<>();
    private final List<Entry> listeners = new CopyOnWriteArrayList<>();
    private ScheduledExecutorService autoSave;
    private volatile boolean dirty;

    public PropertiesConfigService(Path file) {
        this.file = file;
        this.tmp = file.resolveSibling(file.getFileName() + ".tmp");
        this.backup = file.resolveSibling(file.getFileName() + ".bak");
        if (!tryLoad(file)) {
            tryLoad(backup); // fichier absent ou corrompu : on essaie la sauvegarde
        }
    }

    // ---------- Valeurs par défaut ----------

    /** Déclare une valeur par défaut (utilisée si la clé n'est pas dans le fichier). */
    public void setDefault(String key, String value) {
        defaults.put(key, value);
    }

    // ---------- Lecture / écriture ----------

    @Override
    public String get(String key, String defaultValue) {
        String v = values.getProperty(key);
        if (v != null) return v;
        String d = defaults.get(key);
        return d != null ? d : defaultValue;
    }

    @Override
    public int getInt(String key, int defaultValue) {
        String v = get(key, null);
        if (v == null) return defaultValue;
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    @Override
    public synchronized void set(String key, String value) {
        String old = values.getProperty(key);
        if (Objects.equals(old, value)) return;
        values.setProperty(key, value);
        dirty = true;
        notifyListeners(key, value);
    }

    @Override
    public void addListener(String prefix, ConfigListener listener) {
        listeners.add(new Entry(prefix, listener));
    }

    /** Prévient les écouteurs de la clé ; une erreur dans l'un d'eux n'arrête pas les autres. */
    private void notifyListeners(String key, String value) {
        for (Entry e : listeners) {
            if (key.startsWith(e.prefix())) {
                try {
                    e.listener().onChange(key, value);
                } catch (Exception ex) {
                    System.err.println("Config: erreur dans un listener pour " + key + " : " + ex);
                }
            }
        }
    }

    // ---------- Export / import (C11) ----------

    @Override
    public synchronized Map<String, String> snapshot() {
        Map<String, String> copy = new TreeMap<>();
        for (String key : values.stringPropertyNames()) {
            copy.put(key, values.getProperty(key));
        }
        return copy;
    }

    @Override
    public synchronized void replaceAll(Map<String, String> newValues) {
        for (String key : snapshot().keySet()) {
            if (!newValues.containsKey(key) && !SCHEMA_KEY.equals(key)) {
                values.remove(key);
                dirty = true;
                notifyListeners(key, null);   // clé supprimée : plus de valeur
            }
        }
        newValues.forEach(this::set);
    }

    // ---------- Sauvegarde atomique ----------

    @Override
    public synchronized void save() {
        try {
            values.setProperty(SCHEMA_KEY, String.valueOf(SCHEMA_VERSION));
            Files.createDirectories(file.toAbsolutePath().getParent());

            // 1) écrire dans le fichier temporaire + forcer l'écriture sur le disque
            try (FileOutputStream fos = new FileOutputStream(tmp.toFile());
                 Writer w = new OutputStreamWriter(fos, StandardCharsets.UTF_8)) {
                values.store(w, "Tawkit configuration");
                w.flush();
                fos.getFD().sync();
            }

            // 2) garder l'ancien fichier comme sauvegarde
            if (Files.exists(file)) {
                Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
            }

            // 3) renommage atomique : le fichier est soit l'ancien, soit le nouveau
            try {
                Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
        } catch (IOException e) {
            System.err.println("Config: échec de la sauvegarde : " + e);
        }
    }

    /** Sauvegarde automatique toutes les N secondes, seulement si quelque chose a changé. */
    public synchronized void startAutoSave(int periodSeconds) {
        if (autoSave != null) return;
        autoSave = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "tawkit-config-autosave");
            t.setDaemon(true);
            return t;
        });
        autoSave.scheduleAtFixedRate(() -> { if (dirty) save(); },
                periodSeconds, periodSeconds, TimeUnit.SECONDS);
    }

    @Override
    public synchronized void close() {
        if (autoSave != null) autoSave.shutdown();
        if (dirty) save();
    }

    // ---------- Chargement ----------

    private boolean tryLoad(Path p) {
        if (!Files.exists(p)) return false;
        Properties loaded = new Properties();
        try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
            loaded.load(r);
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Config: fichier illisible " + p.getFileName());
            return false;
        }
        // Un fichier valide contient toujours la version du schéma
        if (!loaded.containsKey(SCHEMA_KEY)) {
            System.err.println("Config: fichier invalide " + p.getFileName());
            return false;
        }
        values.clear();
        values.putAll(loaded);
        migrate(getInt(SCHEMA_KEY, 0));
        return true;
    }

    /** Point d'extension : adapter un ancien fichier quand SCHEMA_VERSION augmentera. */
    private void migrate(int fileVersion) {
        if (fileVersion > SCHEMA_VERSION) {
            System.err.println("Config: fichier plus récent que l'application (v" + fileVersion + ")");
        }
        // if (fileVersion < 2) { ... renommer / convertir des clés ... }
    }
}