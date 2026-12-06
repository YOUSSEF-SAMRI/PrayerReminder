package com.tawkit.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackgroundImageTest {

    @TempDir
    Path dir;

    private Path png(String name) throws IOException {
        Path file = dir.resolve(name);
        ImageIO.write(new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB), "png", file.toFile());
        return file;
    }

    @Test
    void validPngIsAcceptedAndLoaded() throws IOException {
        String path = png("fond.png").toString();

        assertNull(BackgroundImage.check(path));
        BufferedImage image = BackgroundImage.load(path);
        assertNotNull(image);
        assertEquals(4, image.getWidth());
    }

    @Test
    void missingFileIsRefused() {
        String error = BackgroundImage.check(dir.resolve("absent.png").toString());

        assertNotNull(error);
        assertTrue(error.contains("introuvable"), error);
    }

    @Test
    void unsupportedExtensionIsRefused() throws IOException {
        Path gif = Files.writeString(dir.resolve("fond.gif"), "x");

        assertTrue(BackgroundImage.check(gif.toString()).contains("format"));
    }

    @Test
    void fileOverOneMegabyteIsRefusedWithItsSize() throws IOException {
        Path big = dir.resolve("gros.png");
        Files.write(big, new byte[(int) BackgroundImage.MAX_BYTES + 1]);

        String error = BackgroundImage.check(big.toString());

        assertNotNull(error);
        assertTrue(error.contains("trop lourde"), error);
    }

    @Test
    void fileThatIsNotAnImageIsRefused() throws IOException {
        Path fake = Files.writeString(dir.resolve("faux.png"), "ceci n'est pas une image");

        assertTrue(BackgroundImage.check(fake.toString()).contains("illisible"));
    }

    @Test
    void loadNeverThrowsAndReturnsNullWhenUnusable() throws IOException {
        assertNull(BackgroundImage.load(null));
        assertNull(BackgroundImage.load(""));
        assertNull(BackgroundImage.load("C:\\n\\existe\\pas.png"));
        assertNull(BackgroundImage.load(Files.writeString(dir.resolve("faux.png"), "x").toString()));
    }
}