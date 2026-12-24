package com.tawkit.core;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fenêtre d'administration (tâche C5) : un onglet par module, boutons Enregistrer et Annuler.
 *
 * <p>Annuler ferme la fenêtre sans rien écrire. Enregistrer valide tous les onglets,
 * puis confie les valeurs à {@link AdminSettings}. La fenêtre se ferme toute seule
 * si la session admin expire (5 minutes d'inactivité).
 *
 * <p>Les textes viennent de {@link I18n} et la fenêtre s'oriente de droite à gauche
 * quand la langue est l'arabe (C10).
 */
public class AdminDialog extends JDialog {

    /** Fréquence de vérification de la session, en millisecondes. */
    private static final int SESSION_CHECK_MS = 5_000;

    private final AuthService auth;
    private final AdminSettings settings;
    private final List<AdminTab> tabs;
    private final I18n i18n;
    private final JTabbedPane pane = new JTabbedPane();
    private final Timer sessionTimer;

    public AdminDialog(Window owner, ConfigService config, AdminSettings settings,
                       AuthService auth, List<AdminTab> tabs, I18n i18n) {
        super(owner, i18n.t("admin.title"), ModalityType.APPLICATION_MODAL);
        this.settings = settings;
        this.auth = auth;
        this.tabs = tabs;
        this.i18n = i18n;

        for (AdminTab tab : tabs) {
            tab.load(config);                       // config -> écran
            pane.addTab(tab.getTitle(), tab.getComponent());
        }

        JButton save = new JButton(i18n.t("admin.save"));
        JButton cancel = new JButton(i18n.t("admin.cancel"));
        save.addActionListener(e -> onSave());
        cancel.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancel);
        buttons.add(save);

        add(pane, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(save);

        // Toute action dans la fenêtre repousse l'expiration de la session.
        pane.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                auth.touch();
            }
        });

        sessionTimer = new Timer(SESSION_CHECK_MS, e -> {
            if (!auth.isLoggedIn()) {
                dispose();
            }
        });
        sessionTimer.start();

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        java.awt.Rectangle screen = java.awt.GraphicsEnvironment
                .getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1040, screen.width), Math.min(700, screen.height));
        setLocationRelativeTo(owner);
        applyComponentOrientation(i18n.orientation());   // droite à gauche pour l'arabe
    }

    /** Valide chaque onglet, rassemble les valeurs, puis les applique. */
    private void onSave() {
        auth.touch();

        for (int i = 0; i < tabs.size(); i++) {
            String error = tabs.get(i).validate();
            if (error != null) {
                pane.setSelectedIndex(i);           // montre l'onglet fautif
                JOptionPane.showMessageDialog(this, error, i18n.t("admin.invalid"),
                        JOptionPane.WARNING_MESSAGE);
                return;                             // on n'écrit rien
            }
        }

        Map<String, String> all = new LinkedHashMap<>();
        for (AdminTab tab : tabs) {
            all.putAll(tab.getValues());            // écran -> Map
        }

        try {
            settings.apply(all);
            dispose();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), i18n.t("admin.refused"),
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    @Override
    public void dispose() {
        sessionTimer.stop();                        // sinon le Timer continue en arrière-plan
        super.dispose();
    }
}