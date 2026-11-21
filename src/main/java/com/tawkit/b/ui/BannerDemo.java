package com.tawkit.b.ui;

import com.tawkit.b.model.ContentContext;
import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;
import com.tawkit.b.rotation.ContentRotator;
import com.tawkit.b.storage.ContentRepository;
import com.tawkit.b.storage.DefaultContents;
import com.tawkit.core.MainWindow;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;

/** Démo : le TextBanner posé dans la vraie fenêtre principale de Marwa. */
public class BannerDemo {

    public static void main(String[] args) {
        ContentRepository repository = new ContentRepository();
        repository.replaceAll(DefaultContents.load());
        repository.add(new ContentItem(ContentType.AYAH, "نص تجريبي قصير", null, ContentContext.ANY, null));
        repository.add(new ContentItem(ContentType.AYAH, "نص تجريبي طويل ".repeat(20), null, ContentContext.ANY, null));
        ContentRotator rotator = new ContentRotator(repository);

        SwingUtilities.invokeLater(() -> createAndShow(rotator));
    }

    private static void createAndShow(ContentRotator rotator) {
        MainWindow window = new MainWindow();

        TextBanner banner = new TextBanner();
        JPanel zone = window.getBannerZone();
        zone.removeAll();                       // on retire l'étiquette provisoire
        zone.setLayout(new BorderLayout());
        zone.add(banner, BorderLayout.CENTER);

        Timer timer = new Timer(4000, event ->
                rotator.next(ContentType.AYAH, ContentContext.ANY)
                       .ifPresent(item -> banner.showText(item.getText())));
        timer.setInitialDelay(0);
        timer.start();

        window.setVisible(true);
    }
}