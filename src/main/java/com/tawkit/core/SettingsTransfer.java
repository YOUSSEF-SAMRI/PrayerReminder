package com.tawkit.core;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

/**
 * Export, import et réinitialisation d'usine des réglages (tâche C11).
 *
 * <p><b>Règles de sécurité :</b> les clés {@code c.auth.*} (hash et sel du mot de passe)
 * ne sont jamais écrites dans un export et jamais lues dans un import ; elles survivent
 * aussi à la réinitialisation d'usine, pour que l'admin puisse se reconnecter.
 *
 * <p><b>Import tout ou rien :</b> le fichier est entièrement validé avant que le moindre
 * réglage ne change. Un fichier invalide ne modifie rien. Les messages d'erreur sont
 * traduits par {@link I18n} (C10).
 *
 * <p>Limite connue : les chemins de fichiers (sons, image de fond) sont des chemins de la
 * machine d'origine ; sur une autre machine, il faudra les corriger dans l'admin.
 */
public class SettingsTransfer {

    /** Taille maximale d'un fichier d'import : 1 Mo. */
    static final long MAX_BYTES = 1_048_576L;

    /** Un fichier d'import ne peut contenir que des clés des modules A, B et C. */
    static final List<String> MODULE_PREFIXES = List.of("a.", "b.", "c.");

    private final TransferableConfig config;
    private final AuditLog audit;
    private final I18n i18n;

    /** Version avec ses propres traductions (la langue suit {@code c.lang} de la config). */
    public SettingsTransfer(TransferableConfig config, AuditLog audit) {
        this(config, audit, new I18n(config));
    }

    public SettingsTransfer(TransferableConfig config, AuditLog audit, I18n i18n) {
        this.config = config;
        this.audit = audit;
        this.i18n = i18n;
    }

    /**
     * Écrit les réglages dans un fichier (UTF-8), sans le mot de passe.
     *
     * @throws IOException si le fichier ne peut pas être écrit
     */
    public void export(Path target) throws IOException {
        Properties out = new Properties();
        for (Map.Entry<String, String> e : config.snapshot().entrySet()) {
            if (isModuleKey(e.getKey()) && !isProtected(e.getKey())) {
                out.setProperty(e.getKey(), e.getValue());
            }
        }
        out.setProperty(PropertiesConfigService.SCHEMA_KEY,
                String.valueOf(PropertiesConfigService.SCHEMA_VERSION));

        Path parent = target.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (Writer w = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
            out.store(w, "Tawkit - export des reglages");
        }
        audit.log("EXPORT", null);
    }

    /**
     * Remplace tous les réglages par ceux d'un fichier exporté, après validation complète.
     *
     * @return un message d'erreur dans la langue active (et rien n'a été modifié),
     *         ou {@code null} si l'import a réussi
     */
    public String importFrom(Path source) {
        Properties in = new Properties();
        try {
            if (!Files.isRegularFile(source)) {
                return i18n.t("import.notFound");
            }
            if (Files.size(source) > MAX_BYTES) {
                return i18n.t("import.tooBig");
            }
            try (Reader r = Files.newBufferedReader(source, StandardCharsets.UTF_8)) {
                in.load(r);
            }
        } catch (IOException | RuntimeException e) {
            return i18n.t("import.unreadable");
        }

        String version = in.getProperty(PropertiesConfigService.SCHEMA_KEY);
        if (version == null) {
            return i18n.t("import.notExport");
        }
        int fileVersion;
        try {
            fileVersion = Integer.parseInt(version.trim());
        } catch (NumberFormatException e) {
            return i18n.t("import.badVersion");
        }
        if (fileVersion > PropertiesConfigService.SCHEMA_VERSION) {
            return i18n.t("import.futureVersion");
        }

        Map<String, String> imported = new TreeMap<>();
        for (String key : in.stringPropertyNames()) {
            if (PropertiesConfigService.SCHEMA_KEY.equals(key)) {
                continue;
            }
            if (isProtected(key)) {
                return i18n.t("import.protectedKey", key);
            }
            if (!isModuleKey(key)) {
                return i18n.t("import.unknownKey", key);
            }
            imported.put(key, in.getProperty(key));
        }

        // Tout est valide : on peut modifier la configuration.
        keepProtectedKeys(imported);
        config.replaceAll(imported);
        config.save();
        audit.log("IMPORT", null);
        return null;
    }

    /** Efface tous les réglages (sauf le mot de passe admin). */
    public void factoryReset() {
        Map<String, String> kept = new TreeMap<>();
        keepProtectedKeys(kept);
        config.replaceAll(kept);
        config.save();
        audit.log("FACTORY_RESET", null);
    }

    /** Recopie dans {@code target} les clés protégées de la configuration actuelle. */
    private void keepProtectedKeys(Map<String, String> target) {
        for (Map.Entry<String, String> e : config.snapshot().entrySet()) {
            if (isProtected(e.getKey())) {
                target.put(e.getKey(), e.getValue());
            }
        }
    }

    private static boolean isProtected(String key) {
        return key.startsWith(AdminSettings.PROTECTED_PREFIX);
    }

    private static boolean isModuleKey(String key) {
        return MODULE_PREFIXES.stream().anyMatch(key::startsWith);
    }
}