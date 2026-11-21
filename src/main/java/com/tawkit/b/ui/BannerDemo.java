package com.tawkit.b.ui;

import com.tawkit.b.model.ContentContext;
import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;
import com.tawkit.b.rotation.ContentRotator;
import com.tawkit.b.storage.ContentRepository;
import com.tawkit.b.storage.DefaultContents;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.ComponentOrientation;
import java.awt.Font;

/** Démo jetable : une fenêtre qui fait tourner des contenus. Sert à comprendre Swing. */
public class BannerDemo {

    public static void main(String[] args) {
        ContentRepository repository = new ContentRepository();
        repository.replaceAll(DefaultContents.load());
        for (int n = 1; n <= 3; n++) {
            repository.add(new ContentItem(ContentType.AYAH, "نص تجريبي " + n, null, ContentContext.ANY, null));
        }
        ContentRotator rotator = new ContentRotator(repository);

        SwingUtilities.invokeLater(() -> createAndShow(rotator));
    }

    private static void createAndShow(ContentRotator rotator) {
        JFrame frame = new JFrame("Tawkit - démo du bandeau");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JLabel label = new JLabel("", SwingConstants.CENTER);
        label.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        label.setFont(new Font("Dialog", Font.PLAIN, 36));
        label.setBorder(BorderFactory.createEmptyBorder(40, 40, 40, 40));

        frame.add(label);
        frame.setSize(800, 300);
        frame.setLocationRelativeTo(null);

        Timer timer = new Timer(3000, event -> showNext(rotator, label));
        timer.setInitialDelay(0);
        timer.start();

        frame.setVisible(true);
    }

    private static void showNext(ContentRotator rotator, JLabel label) {
        rotator.next(ContentType.AYAH, ContentContext.ANY).ifPresentOrElse(
                item -> label.setText(item.getText()),
                () -> label.setText("(aucun contenu)"));
    }
}