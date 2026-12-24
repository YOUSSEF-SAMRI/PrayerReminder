package com.tawkit.b.admin;
import com.tawkit.b.ui.MarqueeBanner;
import com.tawkit.b.adhkar.AdhkarSchedule;
import com.tawkit.b.model.ContentContext;
import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;
import com.tawkit.b.storage.ContentManager;
import com.tawkit.b.ui.ArabicFonts;
import com.tawkit.b.ui.TextBanner;
import com.tawkit.core.AdminTab;
import com.tawkit.core.I18n;
import com.tawkit.core.ConfigService;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.text.ParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Onglet admin « Contenus » : liste filtrable, édition, ordre, activation, aperçu et réglages du module B. */
public class ContentsTab implements AdminTab {

    private final I18n i18n;

    private static final String KEY_AYAH_SEC = "b.rotate.AYAH.sec";
    private static final String KEY_HADITH_SEC = "b.rotate.HADITH.sec";

    private final ContentManager manager;
    private final ContentsEditorModel model = new ContentsEditorModel();

    private final JPanel root = new JPanel(new BorderLayout(8, 8));
    private final JComboBox<String> filterBox = new JComboBox<>();
    private final DefaultListModel<ContentItem> listModel = new DefaultListModel<>();
    private final JList<ContentItem> list = new JList<>(listModel);

    private final JComboBox<ContentType> typeBox = new JComboBox<>(ContentType.values());
    private final JComboBox<ContentContext> contextBox = new JComboBox<>(ContentContext.values());
    private final JTextArea textArea = new JTextArea(5, 30);
    private final JTextField sourceField = new JTextField();
    private final JTextField repetitionsField = new JTextField();
    private final JCheckBox activeBox = new JCheckBox("b.ui.active", true);

    private final JButton addButton = new JButton("b.ui.add");
    private final JButton updateButton = new JButton("b.ui.edit");
    private final JButton deleteButton = new JButton("b.ui.delete");
    private final JButton upButton = new JButton("b.ui.up");
    private final JButton downButton = new JButton("b.ui.down");

    private final TextBanner preview = new TextBanner();

    private final JSpinner ayahSec = spinner(10, 1, 600);
    private final JSpinner hadithSec = spinner(15, 1, 600);
    private final JSpinner afterPrayerMinutes = spinner(5, 1, 30);
    private final JSpinner morningMinutes = spinner(5, 1, 30);
    private final JSpinner eveningMinutes = spinner(5, 1, 30);
    private final JCheckBox morningEnabled = new JCheckBox("b.ui.morning", true);
    private final JCheckBox eveningEnabled = new JCheckBox("b.ui.evening", true);
    private final JComboBox<String> fontBox = new JComboBox<>();
    private boolean fontsLoaded;
        private final JSpinner marqueeSpeed = spinner(MarqueeBanner.DEFAULT_SPEED, 10, 500);
    private final JCheckBox marqueeEnabled = new JCheckBox("b.ui.marquee", true);
    public ContentsTab(ContentManager manager, I18n i18n) {
        this.i18n = i18n;
        this.manager = Objects.requireNonNull(manager, "manager obligatoire");
        build();
        Texts.apply(root, i18n);
    }

    @Override
    public String getTitle() {
        return i18n.t("b.contents.title");
    }

    @Override
    public JComponent getComponent() {
        return root;
    }

    @Override
    public void load(ConfigService config) {
        Texts.apply(root, i18n);
        model.load(manager.getRepository().findAll());
        filterBox.removeItemAt(0);
        filterBox.insertItemAt(i18n.t("b.ui.allTypes"), 0);
        filterBox.setSelectedIndex(0);
        refreshList(null);

        ayahSec.setValue(clamp(config.getInt(KEY_AYAH_SEC, 10), 1, 600));
        hadithSec.setValue(clamp(config.getInt(KEY_HADITH_SEC, 15), 1, 600));
        afterPrayerMinutes.setValue(clamp(config.getInt(AdhkarSchedule.minutesKey(ContentContext.AFTER_PRAYER), 5), 1, 30));
        morningMinutes.setValue(clamp(config.getInt(AdhkarSchedule.minutesKey(ContentContext.MORNING), 5), 1, 30));
        eveningMinutes.setValue(clamp(config.getInt(AdhkarSchedule.minutesKey(ContentContext.EVENING), 5), 1, 30));
        morningEnabled.setSelected(AdhkarSchedule.isEnabled(config, AdhkarSchedule.MORNING_ENABLED_KEY));
        eveningEnabled.setSelected(AdhkarSchedule.isEnabled(config, AdhkarSchedule.EVENING_ENABLED_KEY));

        if (!fontsLoaded) {                         // la liste des polices installées est lue une seule fois
            for (String name : ArabicFonts.choices()) {
                fontBox.addItem(name);
            }
            fontsLoaded = true;
        }
        fontBox.setSelectedItem(config.get(ArabicFonts.KEY, ArabicFonts.BUNDLED_NAME));
        preview.setBaseFont(ArabicFonts.forConfig(config));
        
        marqueeSpeed.setValue(clamp(config.getInt(MarqueeBanner.SPEED_KEY, MarqueeBanner.DEFAULT_SPEED), 10, 500));
        marqueeEnabled.setSelected(AdhkarSchedule.isEnabled(config, MarqueeBanner.ENABLED_KEY));
    }

    /** Appelée seulement quand l'admin clique sur « Enregistrer » : c'est ici que les contenus sont appliqués. */
    @Override
    public Map<String, String> getValues() {
        commitContents();
        Map<String, String> values = new LinkedHashMap<>();
        values.put(KEY_AYAH_SEC, String.valueOf(intOf(ayahSec)));
        values.put(KEY_HADITH_SEC, String.valueOf(intOf(hadithSec)));
        values.put(AdhkarSchedule.minutesKey(ContentContext.AFTER_PRAYER), String.valueOf(intOf(afterPrayerMinutes)));
        values.put(AdhkarSchedule.minutesKey(ContentContext.MORNING), String.valueOf(intOf(morningMinutes)));
        values.put(AdhkarSchedule.minutesKey(ContentContext.EVENING), String.valueOf(intOf(eveningMinutes)));
        values.put(AdhkarSchedule.MORNING_ENABLED_KEY, String.valueOf(morningEnabled.isSelected()));
        values.put(AdhkarSchedule.EVENING_ENABLED_KEY, String.valueOf(eveningEnabled.isSelected()));
        values.put(ArabicFonts.KEY, String.valueOf(fontBox.getSelectedItem()));
        values.put(MarqueeBanner.SPEED_KEY, String.valueOf(intOf(marqueeSpeed)));
        values.put(MarqueeBanner.ENABLED_KEY, String.valueOf(marqueeEnabled.isSelected()));
        return values;
    }

    @Override
    public String validate() {
        try {
            for (JSpinner spinner : new JSpinner[] {ayahSec, hadithSec, afterPrayerMinutes, morningMinutes, eveningMinutes, marqueeSpeed}) {
                spinner.commitEdit();
            }
        } catch (ParseException e) {
            return i18n.t("b.ui.badDuration");
        }
        return null;
    }

    // ---------------------------------------------------------------- construction de l'écran

    private void build() {
        root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        root.setPreferredSize(new Dimension(980, 640));

        filterBox.addItem(i18n.t("b.ui.allTypes"));
        for (ContentType type : ContentType.values()) {
            filterBox.addItem(type.name());
        }
        filterBox.addActionListener(e -> refreshList(null));

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new ItemRenderer(i18n));
        list.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onSelectionChanged();
            }
        });

        JPanel moveButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        moveButtons.add(upButton);
        moveButtons.add(downButton);
        JPanel left = new JPanel(new BorderLayout(4, 4));
        left.add(filterBox, BorderLayout.NORTH);
        left.add(new JScrollPane(list), BorderLayout.CENTER);
        left.add(moveButtons, BorderLayout.SOUTH);
        left.setPreferredSize(new Dimension(380, 0));

        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        textArea.setFont(textArea.getFont().deriveFont(18f));

        JPanel form = new JPanel(new GridBagLayout());
        row(form, 0, "b.ui.type", typeBox);
        row(form, 1, "b.ui.context", contextBox);
        row(form, 2, "b.ui.text", new JScrollPane(textArea));
        row(form, 3, "b.ui.source", sourceField);
        row(form, 4, "b.ui.repetitions", repetitionsField);
        row(form, 5, "", activeBox);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        actions.add(addButton);
        actions.add(updateButton);
        actions.add(deleteButton);
        
                actions.add(new ContentsTransferBar(i18n, root, model::snapshot, imported -> {
            model.load(imported);                    // brouillon seulement : rien n'est appliqué avant « Enregistrer »
            filterBox.setSelectedIndex(0);
            refreshList(null);
        }));
                actions.add(new ContentsReviewBar(i18n, root, model::snapshot));

        preview.setForeground(Color.WHITE);
        JPanel previewPanel = new JPanel(new BorderLayout());
        previewPanel.setBackground(new Color(0x10, 0x18, 0x20));
        previewPanel.setBorder(BorderFactory.createTitledBorder("b.ui.preview"));
        previewPanel.setPreferredSize(new Dimension(0, 130));
        previewPanel.add(preview, BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(4, 8));
        center.add(form, BorderLayout.NORTH);
        center.add(actions, BorderLayout.CENTER);
        center.add(previewPanel, BorderLayout.SOUTH);

        JPanel settings = new JPanel(new GridBagLayout());
        settings.setBorder(BorderFactory.createTitledBorder("b.ui.module"));
        row(settings, 0, "b.ui.ayahSec", ayahSec);
        row(settings, 1, "b.ui.hadithSec", hadithSec);
        row(settings, 2, "b.ui.afterPrayer", afterPrayerMinutes);
        row(settings, 3, "b.ui.morningMin", morningMinutes);
        row(settings, 4, "b.ui.eveningMin", eveningMinutes);
        row(settings, 5, "", morningEnabled);
        row(settings, 6, "", eveningEnabled);
        row(settings, 7, "b.ui.font", fontBox);
        row(settings, 8, "b.ui.speed", marqueeSpeed);
        row(settings, 9, "", marqueeEnabled);

        // Deux sous-onglets : sinon les réglages cachent la liste sur un petit écran.
        JPanel contents = new JPanel(new BorderLayout(8, 8));
        contents.add(left, BorderLayout.WEST);
        contents.add(center, BorderLayout.CENTER);
        JPanel settingsPage = new JPanel(new BorderLayout());
        settingsPage.add(settings, BorderLayout.NORTH);
        javax.swing.JTabbedPane pages = new javax.swing.JTabbedPane();
        pages.addTab("b.ui.texts", contents);
        pages.addTab("b.ui.settings", new JScrollPane(settingsPage));
        root.add(pages, BorderLayout.CENTER);

        addButton.addActionListener(e -> onAdd());
        updateButton.addActionListener(e -> onUpdate());
        deleteButton.addActionListener(e -> onDelete());
        upButton.addActionListener(e -> onMove(true));
        downButton.addActionListener(e -> onMove(false));
        updateButtons();
    }

    private static void row(JPanel panel, int y, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = y;
        c.insets = new Insets(2, 4, 2, 4);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        c.weightx = 0;
        panel.add(new JLabel(label), c);

        c.gridx = 1;
        c.weightx = 1;
        c.fill = (field instanceof JSpinner || field instanceof JCheckBox)
                ? GridBagConstraints.NONE : GridBagConstraints.HORIZONTAL;
        panel.add(field, c);
    }

    private static JSpinner spinner(int value, int min, int max) {
        return new JSpinner(new SpinnerNumberModel(value, min, max, 1));
    }

    // ---------------------------------------------------------------- actions

    private void onAdd() {
        try {
            ContentItem added = model.add((ContentType) typeBox.getSelectedItem(), textArea.getText(),
                    sourceField.getText(), (ContentContext) contextBox.getSelectedItem(),
                    ContentsEditorModel.parseRepetitions(repetitionsField.getText()));
            added.setActive(activeBox.isSelected());
            refreshList(added);
        } catch (IllegalArgumentException e) {
            warn(e.getMessage());
        }
    }

    private void onUpdate() {
        ContentItem selected = list.getSelectedValue();
        if (selected == null) {
            return;
        }
        try {
            model.update(selected, (ContentType) typeBox.getSelectedItem(), textArea.getText(),
                    sourceField.getText(), (ContentContext) contextBox.getSelectedItem(),
                    ContentsEditorModel.parseRepetitions(repetitionsField.getText()), activeBox.isSelected());
            refreshList(selected);
        } catch (IllegalArgumentException e) {
            warn(e.getMessage());
        }
    }

    private void onDelete() {
        ContentItem selected = list.getSelectedValue();
        if (selected == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(root, i18n.t("b.ui.confirmDelete"), i18n.t("b.contents.title"),
                JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            model.remove(selected);
            refreshList(null);
        }
    }

    private void onMove(boolean up) {
        ContentItem selected = list.getSelectedValue();
        if (selected == null) {
            return;
        }
        boolean moved = up ? model.moveUp(selected, currentFilter()) : model.moveDown(selected, currentFilter());
        if (moved) {
            refreshList(selected);
        }
    }

    private void onSelectionChanged() {
        ContentItem selected = list.getSelectedValue();
        if (selected != null) {
            typeBox.setSelectedItem(selected.getType());
            contextBox.setSelectedItem(selected.getContext());
            textArea.setText(selected.getText());
            sourceField.setText(selected.getSource() == null ? "" : selected.getSource());
            repetitionsField.setText(selected.getRepetitions() == null ? "" : String.valueOf(selected.getRepetitions()));
            activeBox.setSelected(selected.isActive());
            preview.showText(selected.getText());
        } else {
            preview.showText("");
        }
        updateButtons();
    }

    private void refreshList(ContentItem toSelect) {
        listModel.clear();
        for (ContentItem item : model.visible(currentFilter())) {
            listModel.addElement(item);
        }
        if (toSelect != null) {
            list.setSelectedValue(toSelect, true);
        } else {
            list.clearSelection();
        }
        updateButtons();
    }

    private void updateButtons() {
        boolean hasSelection = list.getSelectedValue() != null;
        updateButton.setEnabled(hasSelection);
        deleteButton.setEnabled(hasSelection);
        upButton.setEnabled(hasSelection);
        downButton.setEnabled(hasSelection);
    }

    private ContentType currentFilter() {
        int index = filterBox.getSelectedIndex();
        return index <= 0 ? null : ContentType.values()[index - 1];
    }

    private void commitContents() {
        manager.getRepository().replaceAll(model.snapshot());   // effet immédiat, sans redémarrage
        try {
            manager.saveChanges();
        } catch (IOException e) {
            warn(i18n.t("b.ui.saveFailed", e.getMessage()));
        }
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(root, message, i18n.t("b.contents.title"), JOptionPane.WARNING_MESSAGE);
    }

    private static int intOf(JSpinner spinner) {
        return ((Number) spinner.getValue()).intValue();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    /** Une ligne de la liste : [TYPE] début du texte, avec « (inactif) » si le contenu est désactivé. */
    private static final class ItemRenderer extends DefaultListCellRenderer {
        private final I18n i18n;

        ItemRenderer(I18n i18n) {
            this.i18n = i18n;
        }

        @Override
        public java.awt.Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                               boolean selected, boolean focus) {
            super.getListCellRendererComponent(list, value, index, selected, focus);
            ContentItem item = (ContentItem) value;
            String text = item.getText().length() > 50 ? item.getText().substring(0, 50) + "…" : item.getText();
            setText("[" + item.getType() + "] " + text + (item.isActive() ? "" : "   " + i18n.t("b.ui.inactive")));
            return this;
        }
    }
}