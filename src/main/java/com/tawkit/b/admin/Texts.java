package com.tawkit.b.admin;

import com.tawkit.core.I18n;

import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.border.TitledBorder;
import java.awt.Component;
import java.awt.Container;

/**
 * Traduit les libellés d'un onglet : un texte qui commence par « b.ui. » est une clé I18n.
 * La clé est mémorisée, pour pouvoir retraduire après un changement de langue.
 */
final class Texts {

    private Texts() {
    }

    static void apply(Component component, I18n i18n) {
        if (component instanceof JComponent swing) {
            if (swing instanceof JLabel label) {
                label.setText(translate(swing, "text", label.getText(), i18n));
            } else if (swing instanceof AbstractButton button) {
                button.setText(translate(swing, "text", button.getText(), i18n));
            }
            if (swing.getBorder() instanceof TitledBorder border) {
                border.setTitle(translate(swing, "border", border.getTitle(), i18n));
            }
            if (swing instanceof JTabbedPane tabs) {
                for (int i = 0; i < tabs.getTabCount(); i++) {
                    tabs.setTitleAt(i, translate(swing, "tab" + i, tabs.getTitleAt(i), i18n));
                }
            }
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                apply(child, i18n);
            }
        }
    }

    private static String translate(JComponent owner, String slot, String current, I18n i18n) {
        String property = "i18n." + slot;
        if (current != null && current.startsWith("b.ui.")) {
            owner.putClientProperty(property, current);
        }
        Object key = owner.getClientProperty(property);
        return key == null ? current : i18n.t((String) key);
    }
}