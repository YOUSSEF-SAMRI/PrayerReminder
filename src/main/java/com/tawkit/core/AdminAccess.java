package com.tawkit.core;

import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.KeyStroke;
import java.awt.Component;
import java.awt.GridLayout;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import java.util.List;

/**
 * Point d'entrée de l'administration (tâche C5) : F10 ou double-clic sur le nom de
 * la mosquée.
 *
 * <p>Déroulement : si aucun mot de passe n'existe (premier lancement), on en fait choisir
 * un ; sinon on demande le mot de passe, sauf si la session est déjà ouverte. Une fois
 * connecté, on ouvre {@link AdminDialog}. À la fermeture de la fenêtre, la session est
 * terminée : il faudra se reconnecter la prochaine fois.
 *
 * <p>Tous les textes viennent de {@link I18n} (C10).
 */
public class AdminAccess {

    private final JFrame frame;
    private final ConfigService config;
    private final AuthService auth;
    private final AuditLog audit;
    private final AdminSettings settings;
    private final List<AdminTab> tabs;
    private final I18n i18n;

    /** Empêche d'ouvrir deux fenêtres admin en même temps. */
    private boolean opening = false;

    public AdminAccess(JFrame frame, ConfigService config, AuthService auth,
                       AuditLog audit, AdminSettings settings, List<AdminTab> tabs, I18n i18n) {
        this.frame = frame;
        this.config = config;
        this.auth = auth;
        this.audit = audit;
        this.settings = settings;
        this.tabs = tabs;
        this.i18n = i18n;
    }

    /** Branche la touche F10 sur toute la fenêtre principale. */
    public void installShortcut() {
        JComponent root = frame.getRootPane();
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_F10, 0), "openAdmin");
        root.getActionMap().put("openAdmin", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                open();
            }
        });
    }

    /** Double-clic sur un composant (le nom de la mosquée) = ouvrir l'admin. */
    public void bindDoubleClick(Component target) {
        target.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    open();
                }
            }
        });
    }

    /** Ouvre l'administration, après création du mot de passe ou connexion si nécessaire. */
    public void open() {
        if (opening) return;
        opening = true;
        try {
            if (!authenticate()) return;
            new AdminDialog(frame, config, settings, auth, tabs, i18n).setVisible(true); // bloque jusqu'à la fermeture
            auth.logout();
        } finally {
            opening = false;
        }
    }

    /** @return vrai si l'admin est connecté à la fin de la méthode */
    private boolean authenticate() {
        if (!auth.isPasswordSet()) {
            return createPassword();
        }
        if (auth.isLoggedIn()) {
            auth.touch();
            return true;
        }
        if (auth.isLocked()) {
            showError(i18n.t("access.locked", auth.lockRemainingSeconds()));
            return false;
        }
        return askPassword();
    }

    /** Premier lancement : l'admin choisit son mot de passe (saisi deux fois). */
    private boolean createPassword() {
        JPasswordField first = new JPasswordField(20);
        JPasswordField second = new JPasswordField(20);
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 4));
        form.add(new JLabel(i18n.t("access.firstRun.choose", Pbkdf2AuthService.MIN_LENGTH)));
        form.add(first);
        form.add(new JLabel(i18n.t("access.firstRun.confirm")));
        form.add(second);

        while (true) {
            int choice = JOptionPane.showConfirmDialog(frame, form, i18n.t("access.firstRun.title"),
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) {
                return false;
            }
            char[] a = first.getPassword();
            char[] b = second.getPassword();
            try {
                if (!Arrays.equals(a, b)) {
                    showError(i18n.t("access.mismatch"));
                } else if (a.length < Pbkdf2AuthService.MIN_LENGTH) {
                    showError(i18n.t("access.tooShort", Pbkdf2AuthService.MIN_LENGTH));
                } else {
                    auth.setPassword(a);
                    audit.log("PASSWORD_SET", null);
                    return true;
                }
            } finally {
                Arrays.fill(a, '\0');
                Arrays.fill(b, '\0');
                first.setText("");
                second.setText("");
            }
        }
    }

    /** Connexion normale : une tentative par ouverture de la boîte. */
    private boolean askPassword() {
        JPasswordField field = new JPasswordField(20);
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 4));
        form.add(new JLabel(i18n.t("access.login.prompt")));
        form.add(field);

        int choice = JOptionPane.showConfirmDialog(frame, form, i18n.t("access.login.title"),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return false;
        }
        char[] password = field.getPassword();
        try {
            if (auth.login(password)) {
                audit.log("LOGIN_OK", null);
                return true;
            }
        } finally {
            Arrays.fill(password, '\0');
        }
        audit.log("LOGIN_FAIL", null);
        if (auth.isLocked()) {
            showError(i18n.t("access.lockedNow", auth.lockRemainingSeconds()));
        } else {
            showError(i18n.t("access.wrong"));
        }
        return false;
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(frame, message, i18n.t("admin.title"), JOptionPane.WARNING_MESSAGE);
    }
}