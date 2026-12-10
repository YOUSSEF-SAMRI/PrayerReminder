package com.tawkit.a.ui;

import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Affiche le titre et le compte à rebours. Appeler update() dans le thread Swing. */
public class CountdownPanel extends JPanel {

    private final JLabel title = new JLabel("", SwingConstants.CENTER);
    private final JLabel time = new JLabel("--:--:--", SwingConstants.CENTER);

    public CountdownPanel() {
        setOpaque(false);
        setLayout(new GridLayout(2, 1));
        title.setFont(title.getFont().deriveFont(Font.PLAIN, 32f));
        time.setFont(time.getFont().deriveFont(Font.BOLD, 72f));
        add(title);
        add(time);
    }

    public void update(String titleText, String countdownText) {
        title.setText(titleText);
        time.setText(countdownText);
    }
}