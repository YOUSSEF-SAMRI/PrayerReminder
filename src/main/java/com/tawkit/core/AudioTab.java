package com.tawkit.core;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Onglet « Audio » de la fenêtre admin (tâche C8) : choix des fichiers audio de l'adhan,
 * de l'adhan de Fajr, de l'alerte d'iqama et de l'alerte avant la prière.
 *
 * <p>Clés : {@code c.audio.adhan}, {@code c.audio.adhanFajr}, {@code c.audio.iqama},
 * {@code c.audio.before}. Un champ vide signifie « pas de son ». Le bouton « Tester »
 * joue le fichier au volume enregistré ({@code c.volume}) ; on utilise le même lecteur
 * que {@link AudioService}, donc un test coupe le son en cours au lieu de s'y superposer.
 * Les textes viennent de {@link I18n} (C10).
 */
public class AudioTab implements AdminTab {

    /** Extensions acceptées : celles que {@link SoundPlayer} sait lire. */
    static final List<String> SUPPORTED = List.of(".wav", ".mp3");

    /** Une ligne de l'onglet : la clé de config, la clé de son libellé et ses composants. */
    private record Row(String key, String labelKey, JTextField field,
                       JLabel label, JButton browse, JButton test) {
    }

    private static Row row(String key, String labelKey) {
        return new Row(key, labelKey, new JTextField(32), new JLabel(), new JButton(), new JButton());
    }

    private final List<Row> rows = List.of(
            row(AudioService.KEY_ADHAN, "audio.adhan"),
            row(AudioService.KEY_ADHAN_FAJR, "audio.adhanFajr"),
            row(AudioService.KEY_IQAMA, "audio.iqama"),
            row(AudioService.KEY_BEFORE, "audio.before"));

    private final JButton stop = new JButton();
    private final AudioPlayer player;
    private final I18n i18n;
    private final JPanel panel;
    private ConfigService config;

    /**
     * @param player lecteur partagé avec {@link AudioService} (pour le bouton « Tester »)
     * @param i18n   traductions
     */
    public AudioTab(AudioPlayer player, I18n i18n) {
        this.player = player;
        this.i18n = i18n;
        this.panel = buildPanel();
        applyTexts();
    }

    @Override
    public String getTitle() {
        return i18n.t("audio.title");
    }

    @Override
    public JComponent getComponent() {
        return panel;
    }

    @Override
    public void load(ConfigService config) {
        this.config = config;
        applyTexts();
        for (Row row : rows) {
            row.field().setText(config.get(row.key(), ""));
        }
    }

    @Override
    public Map<String, String> getValues() {
        Map<String, String> values = new LinkedHashMap<>();
        for (Row row : rows) {
            values.put(row.key(), row.field().getText().trim());
        }
        return values;
    }

    /** Refuse un chemin qui n'existe pas ou qui n'est pas d'un format géré. */
    @Override
    public String validate() {
        for (Row row : rows) {
            String path = row.field().getText().trim();
            if (path.isEmpty()) {
                continue;                       // champ vide = pas de son : autorisé
            }
            String error = checkFile(path);
            if (error != null) {
                return i18n.t(row.labelKey()) + " : " + error;
            }
        }
        return null;
    }

    /**
     * Vérifie un chemin de fichier audio.
     *
     * @return un message d'erreur dans la langue active, ou {@code null} si le fichier est utilisable
     */
    private String checkFile(String path) {
        Path file;
        try {
            file = Path.of(path);
        } catch (InvalidPathException e) {
            return i18n.t("audio.invalidPath");
        }
        if (!Files.isRegularFile(file)) {
            return i18n.t("audio.notFound");
        }
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (SUPPORTED.stream().noneMatch(name::endsWith)) {
            return i18n.t("audio.format", String.join(", ", SUPPORTED));
        }
        return null;
    }

    /** Réécrit tous les libellés dans la langue active. */
    private void applyTexts() {
        for (Row row : rows) {
            row.label().setText(i18n.t(row.labelKey()));
            row.browse().setText(i18n.t("audio.browse"));
            row.test().setText(i18n.t("audio.test"));
        }
        stop.setText(i18n.t("audio.stop"));
    }

    private JPanel buildPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 8, 6, 8);
        c.anchor = GridBagConstraints.WEST;

        int y = 0;
        for (Row row : rows) {
            row.browse().addActionListener(e -> browse(row));
            row.test().addActionListener(e -> test(row));

            c.gridy = y++;
            c.gridx = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
            p.add(row.label(), c);
            c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
            p.add(row.field(), c);
            c.gridx = 2; c.weightx = 0; c.fill = GridBagConstraints.NONE;
            p.add(row.browse(), c);
            c.gridx = 3;
            p.add(row.test(), c);
        }

        stop.addActionListener(e -> player.stop());
        c.gridy = y++;
        c.gridx = 1; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        p.add(stop, c);

        // Pousse tout vers le haut.
        c.gridx = 0; c.gridy = y; c.weighty = 1;
        p.add(new JLabel(), c);
        return p;
    }

    private void browse(Row row) {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter(i18n.t("audio.fileFilter"), "wav", "mp3"));
        String current = row.field().getText().trim();
        if (!current.isEmpty()) {
            chooser.setSelectedFile(new java.io.File(current));
        }
        if (chooser.showOpenDialog(panel) == JFileChooser.APPROVE_OPTION) {
            row.field().setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void test(Row row) {
        String path = row.field().getText().trim();
        if (path.isEmpty()) {
            message(i18n.t("audio.noFile"));
            return;
        }
        String error = checkFile(path);
        if (error != null) {
            message(i18n.t(row.labelKey()) + " : " + error);
            return;
        }
        int volume = config == null
                ? GeneralTab.DEFAULT_VOLUME
                : config.getInt(GeneralTab.KEY_VOLUME, GeneralTab.DEFAULT_VOLUME);
        try {
            player.stop();
            player.play(Path.of(path), Math.max(0, Math.min(100, volume)));
        } catch (IOException e) {
            message(i18n.t("audio.playFail", e.getMessage()));
        }
    }

    private void message(String text) {
        JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(panel), text,
                i18n.t("audio.title"), JOptionPane.WARNING_MESSAGE);
    }
}