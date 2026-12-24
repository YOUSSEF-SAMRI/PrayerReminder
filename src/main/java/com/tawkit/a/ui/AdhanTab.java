package com.tawkit.a.ui;

import com.tawkit.a.config.AConfig;
import com.tawkit.a.model.Prayer;
import com.tawkit.core.AdminTab;
import com.tawkit.core.BackgroundImage;
import com.tawkit.core.ConfigService;
import com.tawkit.core.I18n;
import java.awt.Color;
import java.awt.ComponentOrientation;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JColorChooser;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Onglet « Écrans d'adhan » : apparence de l'écran de chaque prière. */
public class AdhanTab implements AdminTab {

    private record Fields(JTextField bg, JTextField fg, JTextField message, JTextField image) { }

    private final I18n i18n;
    private final Map<Prayer, Fields> rows = new EnumMap<>(Prayer.class);
    private final JTextField seconds = new JTextField(5);
    private final JPanel panel = new JPanel(new GridBagLayout());
    private final JScrollPane scroll = new JScrollPane(panel);

    public AdhanTab(I18n i18n) {
        this.i18n = i18n;
        for (Prayer p : Prayer.values()) {
            if (p.hasAdhan()) {
                rows.put(p, new Fields(colorInput(), colorInput(),
                        new JTextField(16), new JTextField(14)));
            }
        }
    }

    /** Un code couleur se lit de gauche à droite, même quand la fenêtre est en arabe. */
    private static JTextField colorInput() {
        return new JTextField(7) {
            @Override
            public void setComponentOrientation(ComponentOrientation ignored) {
                super.setComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);
            }
        };
    }

    @Override
    public String getTitle() {
        return i18n.t("a.adhan.tab");
    }

    @Override
    public JComponent getComponent() {
        return scroll;
    }

    @Override
    public void load(ConfigService config) {
        build();                                    // les libellés suivent la langue active
        seconds.setText(config.get(AConfig.KEY_ADHAN_SECONDS, "0"));
        rows.forEach((p, f) -> {
            f.bg().setText(config.get(AConfig.adhanKey(p, "bg"), hex(AdhanStyle.defaultBackground(p))));
            f.fg().setText(config.get(AConfig.adhanKey(p, "fg"), hex(AdhanStyle.defaultForeground(p))));
            f.message().setText(config.get(AConfig.adhanKey(p, "message"), ""));
            f.image().setText(config.get(AConfig.adhanKey(p, "image"), ""));
        });
    }

    @Override
    public Map<String, String> getValues() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put(AConfig.KEY_ADHAN_SECONDS, seconds.getText().trim());
        rows.forEach((p, f) -> {
            values.put(AConfig.adhanKey(p, "bg"), f.bg().getText().trim());
            values.put(AConfig.adhanKey(p, "fg"), f.fg().getText().trim());
            values.put(AConfig.adhanKey(p, "message"), f.message().getText().trim());
            values.put(AConfig.adhanKey(p, "image"), f.image().getText().trim());
        });
        return values;
    }

    @Override
    public String validate() {
        if (!seconds.getText().trim().matches("\\d{1,3}") || Integer.parseInt(seconds.getText().trim()) > 900) {
            return i18n.t("a.adhan.badSeconds");
        }
        for (Map.Entry<Prayer, Fields> row : rows.entrySet()) {
            Fields f = row.getValue();
            String name = i18n.t(row.getKey().i18nKey());
            for (JTextField color : new JTextField[] {f.bg(), f.fg()}) {
                if (!color.getText().trim().matches("#[0-9a-fA-F]{6}")) {
                    return name + " : " + i18n.t("a.adhan.badColor");
                }
            }
            String image = f.image().getText().trim();
            String error = image.isEmpty() ? null : BackgroundImage.check(image, i18n);
            if (error != null) {
                return name + " : " + error;
            }
        }
        return null;
    }

    private void build() {
        panel.removeAll();
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridy = 0;
        c.gridx = 0; c.gridwidth = 4;
        panel.add(new JLabel(i18n.t("a.adhan.seconds")), c);
        c.gridx = 4; c.gridwidth = 1;
        panel.add(seconds, c);

        c.gridy = 1;
        String[] headers = {"", "a.adhan.col.bg", "a.adhan.col.fg", "a.adhan.col.message", "a.adhan.col.image"};
        for (int i = 1; i < headers.length; i++) {
            c.gridx = i;
            panel.add(new JLabel(i18n.t(headers[i])), c);
        }

        int y = 2;
        for (Map.Entry<Prayer, Fields> row : rows.entrySet()) {
            Fields f = row.getValue();
            c.gridy = y++;
            c.gridx = 0;
            panel.add(new JLabel(i18n.t(row.getKey().i18nKey())), c);
            c.gridx = 1;
            panel.add(colorField(f.bg()), c);
            c.gridx = 2;
            panel.add(colorField(f.fg()), c);
            c.gridx = 3; c.weightx = 1;
            panel.add(f.message(), c);
            c.gridx = 4;
            panel.add(f.image(), c);
            c.weightx = 0;
            c.gridx = 5;
            panel.add(browseButton(f.image()), c);
        }

        c.gridx = 0; c.gridy = y; c.weighty = 1;
        panel.add(new JLabel(), c);
    }

    private JComponent colorField(JTextField field) {
        JPanel box = new JPanel();
        box.setOpaque(false);
        JButton pick = new JButton("…");
        pick.addActionListener(e -> {
            Color chosen = JColorChooser.showDialog(panel, getTitle(),
                    AdhanStyle.color(field.getText(), Color.BLACK));
            if (chosen != null) {
                field.setText(hex(chosen));
            }
        });
        box.add(field);
        box.add(pick);
        return box;
    }

    private JButton browseButton(JTextField field) {
        JButton browse = new JButton(i18n.t("appearance.browse"));
        browse.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new FileNameExtensionFilter(
                    i18n.t("appearance.fileFilter"), "jpg", "jpeg", "png"));
            if (chooser.showOpenDialog(panel) == JFileChooser.APPROVE_OPTION) {
                field.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });
        return browse;
    }

    private static String hex(Color color) {
        return String.format("#%06X", color.getRGB() & 0xFFFFFF);
    }
}