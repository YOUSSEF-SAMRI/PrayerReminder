package com.tawkit.core;

import com.tawkit.b.ui.ArabicFonts;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import javax.swing.border.TitledBorder;
import javax.swing.text.JTextComponent;
import javax.swing.text.StyleContext;
import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ContainerEvent;
import java.awt.event.HierarchyEvent;

/**
 * Police de l'écriture arabe pour toutes les fenêtres (écrans, calques, admin, dialogues).
 *
 * <p>Clé {@code c.font.arabic} : vide = police d'origine, sinon le nom d'une police installée,
 * « Amiri », ou le chemin d'un fichier .ttf / .otf. La police remplace seulement la famille :
 * chaque composant garde sa taille et son style. Elle n'est posée que sur les composants
 * en langue arabe (interface en arabe, ou texte contenant de l'arabe).
 */
public final class UiFontService {

    public static final String KEY = "c.font.arabic";

    private static final String ORIGINAL = "tawkit.font.original";
    private static final String WATCHED = "tawkit.font.watched";

    private final ConfigService config;
    private final I18n i18n;
    private Font chosen;                                    // null = polices d'origine

    public UiFontService(ConfigService config, I18n i18n) {
        this.config = config;
        this.i18n = i18n;
    }

    /** À appeler une fois, dans le thread Swing, avant d'afficher la fenêtre. */
    public void install() {
        chosen = load(config.get(KEY, ""));
        // Tout composant ajouté ou affiché plus tard (calques, admin, dialogues) est traité aussi.
        Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
            if (event instanceof ContainerEvent c && c.getID() == ContainerEvent.COMPONENT_ADDED) {
                apply(c.getChild());
            } else if (event instanceof HierarchyEvent h
                    && (h.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0
                    && h.getComponent().isShowing()) {
                apply(h.getComponent());
            }
        }, AWTEvent.CONTAINER_EVENT_MASK | AWTEvent.HIERARCHY_EVENT_MASK);
        config.addListener(KEY, (key, value) -> SwingUtilities.invokeLater(() -> {
            chosen = load(value);
            applyAll();
        }));
        i18n.addChangeListener(this::applyAll);
        applyAll();
    }

    private void applyAll() {
        for (Window window : Window.getWindows()) {
            apply(window);
            window.revalidate();
            window.repaint();
        }
    }

    /** @return la police demandée, ou null pour garder les polices d'origine */
    static Font load(String value) {
        String wanted = value == null ? "" : value.trim();
        if (wanted.isEmpty()) {
            return null;
        }
        String lower = wanted.toLowerCase(java.util.Locale.ROOT);
        if (lower.endsWith(".ttf") || lower.endsWith(".otf")) {
            try {
                return register(Font.createFont(Font.TRUETYPE_FONT, new java.io.File(wanted)));
            } catch (java.awt.FontFormatException | java.io.IOException e) {
                System.err.println("Police illisible : " + wanted);
                return null;
            }
        }
        return register(ArabicFonts.resolve(wanted));
    }

    /** Sans cet enregistrement, les textes HTML (messages sur plusieurs lignes) ignorent la police. */
    private static Font register(Font font) {
        java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
        return font;
    }

    void apply(Component component) {
        if (component instanceof JComponent jc) {
            if (jc.getClientProperty(WATCHED) == null) {
                jc.putClientProperty(WATCHED, Boolean.TRUE);
                // Le texte change après coup (compte à rebours, nom de la prière...).
                jc.addPropertyChangeListener("text", e -> applyOne(jc));
            }
            applyOne(jc);
            if (jc.getBorder() instanceof TitledBorder titled && chosen != null && i18n.isRtl()) {
                titled.setTitleFont(derive(chosen, Font.BOLD, 13f));
            }
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                apply(child);
            }
        }
    }

    private void applyOne(JComponent component) {
        Font current = component.getFont();
        if (current == null) {
            return;
        }
        Font original = (Font) component.getClientProperty(ORIGINAL);
        String text = textOf(component);
        boolean wanted = chosen != null && (i18n.isRtl() || hasArabic(text));
        if (wanted) {
            Font font = derive(chosen, current.getStyle(), current.getSize2D());
            // Une police sans les lettres nécessaires afficherait des carrés : on la refuse ici.
            if (font.canDisplayUpTo(text.isEmpty() ? "\u0627" : text) == -1 || text.startsWith("<html")) {
                if (original == null) {
                    component.putClientProperty(ORIGINAL, current);
                }
                if (!font.equals(current)) {
                    component.setFont(font);
                }
                return;
            }
        }
        if (original != null) {
            component.putClientProperty(ORIGINAL, null);
            component.setFont(original.deriveFont(current.getStyle(), current.getSize2D()));
        }
    }

    /** Police installée : passe par StyleContext, qui ajoute une police de secours. */
    private static Font derive(Font base, int style, float size) {
        Font font = base.deriveFont(style, size);
        if (!ArabicFonts.BUNDLED_NAME.equalsIgnoreCase(base.getFamily())
                && font.canDisplay('A')) {
            return font;
        }
        Font fallback = StyleContext.getDefaultStyleContext().getFont(base.getFamily(), style, Math.round(size));
        return fallback.getFamily().equals(base.getFamily()) ? fallback : font;
    }

    private static String textOf(JComponent c) {
        String text = null;
        if (c instanceof JLabel label) {
            text = label.getText();
        } else if (c instanceof javax.swing.AbstractButton button) {
            text = button.getText();
        } else if (c instanceof JTextComponent field) {
            text = field.getText();
        }
        return text == null ? "" : text;
    }

    static boolean hasArabic(String text) {
        return text.codePoints().anyMatch(cp -> Character.UnicodeScript.of(cp) == Character.UnicodeScript.ARABIC);
    }
}