package com.tawkit.core;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Onglet « Apparence » de la fenêtre admin (tâche C7) : image de fond d'écran et mode
 * plein écran sans bordures pour la TV.
 *
 * <p>Clés : {@code c.background.image} (champ vide = pas d'image : couleur du thème) et
 * {@code c.fullscreen}. L'enregistrement est refusé si l'image est absente, n'est pas jpg
 * ou png, dépasse 1 Mo ou est illisible.
 */
public class AppearanceTab implements AdminTab {

    private final JTextField image = new JTextField(32);
    private final JCheckBox fullscreen = new JCheckBox("Plein écran sans bordures (pour la TV)");
    private final JPanel panel = buildPanel();

    @Override
    public String getTitle() {
        return "Apparence";
    }

    @Override
    public JComponent getComponent() {
        return panel;
    }

    @Override
    public void load(ConfigService config) {
        image.setText(config.get(BackgroundImage.KEY_IMAGE, ""));
        fullscreen.setSelected(Boolean.parseBoolean(
                config.get(FullscreenService.KEY_FULLSCREEN, "false").trim()));
    }

    @Override
    public Map<String, String> getValues() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put(BackgroundImage.KEY_IMAGE, image.getText().trim());
        values.put(FullscreenService.KEY_FULLSCREEN, String.valueOf(fullscreen.isSelected()));
        return values;
    }

    @Override
    public String validate() {
        String path = image.getText().trim();
        if (path.isEmpty()) {
            return null;                          // pas d'image : autorisé
        }
        String error = BackgroundImage.check(path);
        return error == null ? null : "Image de fond : " + error;
    }

    private JPanel buildPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 8, 6, 8);
        c.anchor = GridBagConstraints.WEST;

        JButton browse = new JButton("Parcourir…");
        JButton remove = new JButton("Retirer");
        browse.addActionListener(e -> browse());
        remove.addActionListener(e -> image.setText(""));

        c.gridy = 0;
        c.gridx = 0; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        p.add(new JLabel("Image de fond (jpg ou png, 1 Mo max)"), c);
        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        p.add(image, c);
        c.gridx = 2; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        p.add(browse, c);
        c.gridx = 3;
        p.add(remove, c);

        c.gridy = 1;
        c.gridx = 0; c.gridwidth = 4;
        p.add(fullscreen, c);
        c.gridwidth = 1;

        // Pousse tout vers le haut.
        c.gridx = 0; c.gridy = 2; c.weighty = 1;
        p.add(new JLabel(), c);
        return p;
    }

    private void browse() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Images (jpg, png)", "jpg", "jpeg", "png"));
        String current = image.getText().trim();
        if (!current.isEmpty()) {
            chooser.setSelectedFile(new java.io.File(current));
        }
        if (chooser.showOpenDialog(panel) == JFileChooser.APPROVE_OPTION) {
            image.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }
}