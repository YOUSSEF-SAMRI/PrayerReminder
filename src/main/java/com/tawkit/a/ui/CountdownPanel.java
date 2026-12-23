package com.tawkit.a.ui;

import java.awt.Font;
import java.awt.BorderLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Affiche le titre et le compte à rebours. Appeler update() dans le thread Swing. */
public class CountdownPanel extends JPanel {

    private final JLabel title = new JLabel("", SwingConstants.CENTER);
    private final JLabel time = new JLabel("--:--:--", SwingConstants.CENTER);

    public CountdownPanel() {
        setOpaque(false);
        setLayout(new BorderLayout());
        title.setFont(title.getFont().deriveFont(Font.PLAIN, 28f));
        time.setFont(time.getFont().deriveFont(Font.BOLD, 64f));
        add(title, BorderLayout.NORTH);
        add(time, BorderLayout.CENTER);
    }

    public void update(String titleText, String countdownText) {
        title.setText(titleText);
        time.setText(countdownText);
    }
}