package com.tawkit.b.admin;

import com.tawkit.b.adhkar.AdhkarSchedule;
import com.tawkit.b.slides.SlideImages;
import com.tawkit.b.slides.SlideLibrary;
import com.tawkit.b.slides.SlideShowController;
import com.tawkit.core.AdminTab;
import com.tawkit.core.I18n;
import com.tawkit.core.ConfigService;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.text.ParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Onglet admin « Slides » : images à afficher après les adhkar. Les ajouts et suppressions sont immédiats. */
public class SlidesTab implements AdminTab {

    private final I18n i18n;

    private static final String TITLE = "Slides";
    private static final int PREVIEW_WIDTH = 360;
    private static final int PREVIEW_HEIGHT = 220;

    private final SlideLibrary library;
    private final JPanel root = new JPanel(new BorderLayout(8, 8));
    private final DefaultListModel<String> listModel = new DefaultListModel<>();
    private final JList<String> list = new JList<>(listModel);
    private final JLabel preview = new JLabel("", SwingConstants.CENTER);
    private final JButton importButton = new JButton("Importer une image…");
    private final JButton deleteButton = new JButton("Supprimer");
    private final JSpinner seconds = new JSpinner(new SpinnerNumberModel(10, 1, 600, 1));
    private final JCheckBox enabled = new JCheckBox("Afficher les slides après les adhkar, jusqu'à la prière suivante", true);

    public SlidesTab(SlideLibrary library, I18n i18n) {
        this.i18n = i18n;
        this.library = Objects.requireNonNull(library, "library obligatoire");
        build();
    }

    @Override
    public String getTitle() {
        return i18n.t("b.slides.title");
    }

    @Override
    public JComponent getComponent() {
        return root;
    }

    @Override
    public void load(ConfigService config) {
        refreshList(null);
        seconds.setValue(Math.max(1, Math.min(600, config.getInt(SlideShowController.SECONDS_KEY, 10))));
        enabled.setSelected(AdhkarSchedule.isEnabled(config, SlideShowController.ENABLED_KEY));
    }

    @Override
    public Map<String, String> getValues() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put(SlideShowController.SECONDS_KEY, String.valueOf(((Number) seconds.getValue()).intValue()));
        values.put(SlideShowController.ENABLED_KEY, String.valueOf(enabled.isSelected()));
        return values;
    }

    @Override
    public String validate() {
        try {
            seconds.commitEdit();
        } catch (ParseException e) {
            return "La durée d'une slide n'est pas un nombre valide.";
        }
        return null;
    }

    private void build() {
        root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        root.setPreferredSize(new Dimension(980, 640));

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onSelectionChanged();
            }
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        buttons.add(importButton);
        buttons.add(deleteButton);
        JPanel left = new JPanel(new BorderLayout(4, 4));
        left.add(new JLabel("Images (jpg ou png, 1 Mo au maximum) :"), BorderLayout.NORTH);
        left.add(new JScrollPane(list), BorderLayout.CENTER);
        left.add(buttons, BorderLayout.SOUTH);
        left.setPreferredSize(new Dimension(380, 0));

        preview.setBorder(BorderFactory.createTitledBorder("Aperçu"));
        preview.setPreferredSize(new Dimension(PREVIEW_WIDTH + 40, PREVIEW_HEIGHT + 40));

        JPanel settings = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        settings.setBorder(BorderFactory.createTitledBorder("Réglages"));
        settings.add(enabled);
        settings.add(new JLabel("Durée d'une slide (secondes) :"));
        settings.add(seconds);

        JLabel note = new JLabel("Les images ajoutées ou supprimées sont prises en compte tout de suite. "
                + "Les réglages ci-dessus sont appliqués avec « Enregistrer ».");

        JPanel bottom = new JPanel(new BorderLayout(4, 4));
        bottom.add(settings, BorderLayout.CENTER);
        bottom.add(note, BorderLayout.SOUTH);

        root.add(left, BorderLayout.WEST);
        root.add(preview, BorderLayout.CENTER);
        root.add(bottom, BorderLayout.SOUTH);

        importButton.addActionListener(e -> onImport());
        deleteButton.addActionListener(e -> onDelete());
        updateButtons();
    }

    private void onImport() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Importer une image");
        chooser.setFileFilter(new FileNameExtensionFilter("Images (jpg, png)", "jpg", "jpeg", "png"));
        if (chooser.showOpenDialog(root) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        SlideLibrary.ImportResult result = library.importFile(chooser.getSelectedFile().toPath());
        if (result.ok()) {
            refreshList(result.stored().getFileName().toString());
        } else {
            JOptionPane.showMessageDialog(root, "Image refusée : " + result.message(), TITLE,
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    private void onDelete() {
        String selected = list.getSelectedValue();
        if (selected == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(root, "Supprimer « " + selected + " » ?", TITLE,
                JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            library.delete(selected);
            refreshList(null);
        }
    }

    private void onSelectionChanged() {
        String selected = list.getSelectedValue();
        preview.setIcon(null);
        preview.setText("");
        if (selected != null) {
            Optional<BufferedImage> image = SlideImages.load(library.getDirectory().resolve(selected));
            if (image.isPresent()) {
                preview.setIcon(new ImageIcon(scaled(image.get())));
            } else {
                preview.setText("Image illisible : elle sera ignorée.");
            }
        }
        updateButtons();
    }

    private static Image scaled(BufferedImage image) {
        double scale = Math.min(1.0, Math.min((double) PREVIEW_WIDTH / image.getWidth(),
                (double) PREVIEW_HEIGHT / image.getHeight()));
        int width = Math.max(1, (int) Math.round(image.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(image.getHeight() * scale));
        return image.getScaledInstance(width, height, Image.SCALE_SMOOTH);
    }

    private void refreshList(String toSelect) {
        listModel.clear();
        for (Path file : library.list()) {
            listModel.addElement(file.getFileName().toString());
        }
        if (toSelect != null) {
            list.setSelectedValue(toSelect, true);
        } else {
            list.clearSelection();
        }
        onSelectionChanged();
    }

    private void updateButtons() {
        deleteButton.setEnabled(list.getSelectedValue() != null);
    }
}