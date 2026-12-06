package com.tawkit.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackgroundImageTest {

    @TempDir
    Path dir;

    private final InMemoryConfig config = new InMemoryConfig();
    private final I18n i18n = new I18n(config);     // langue par défaut : français

    private Path png(String name) throws IOException {
        Path file = dir.resolve(name);
        ImageIO.write(new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB), "png", file.toFile());
        return file;
    }

    private String check(Path file) {
        return BackgroundImage.check(file.toString(), i18n);
    }

    @Test
    void validPngIsAcceptedAndLoaded() throws IOException {
        Path file = png("fond.png");

        assertNull(check(file));
        BufferedImage image = BackgroundImage.load(file.toString());
        assertNotNull(image);
        assertEquals(4, image.getWidth());
    }

    @Test
    void missingFileIsRefused() {
        String error = check(dir.resolve("absent.png"));

        assertNotNull(error);
        assertTrue(error.contains("introuvable"), error);
    }

    @Test
    void unsupportedExtensionIsRefused() throws IOException {
        Path gif = Files.writeString(dir.resolve("fond.gif"), "x");

        assertTrue(check(gif).contains("format"));
    }

    @Test
    void fileOverOneMegabyteIsRefusedWithItsSize() throws IOException {
        Path big = dir.resolve("gros.png");
        Files.write(big, new byte[(int) BackgroundImage.MAX_BYTES + 1]);

        String error = check(big);

        assertNotNull(error);
        assertTrue(error.contains("trop lourde"), error);
        assertTrue(error.contains("1024"), error);
    }

    @Test
    void fileThatIsNotAnImageIsRefused() throws IOException {
        Path fake = Files.writeString(dir.resolve("faux.png"), "ceci n'est pas une image");

        assertTrue(check(fake).contains("illisible"));
    }

    @Test
    void errorMessagesFollowTheLanguage() {
        Path missing = dir.resolve("absent.png");
        String french = check(missing);
        config.set(GeneralTab.KEY_LANG, "en");

        String english = check(missing);

        assertNotEquals(french, english);
        assertTrue(english.contains("not found"), english);
    }

    @Test
    void loadNeverThrowsAndReturnsNullWhenUnusable() throws IOException {
        assertNull(BackgroundImage.load(null));
        assertNull(BackgroundImage.load(""));
        assertNull(BackgroundImage.load("C:\\n\\existe\\pas.png"));
        assertNull(BackgroundImage.load(Files.writeString(dir.resolve("faux.png"), "x").toString()));
    }
}