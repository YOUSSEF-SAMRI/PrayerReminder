package com.tawkit.b.slides;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Locale;
import java.util.Optional;

/** Lecture sûre des images de slides : une image illisible est ignorée, elle ne bloque jamais l'affichage. */
public final class SlideImages {

    private SlideImages() {
        // classe utilitaire
    }

    /** @return null si le fichier est une image jpg ou png acceptable, sinon le motif du refus */
    public static String problem(Path file) {
        try {
            long size = Files.size(file);
            if (size > SlideLibrary.MAX_BYTES) {
                return "Le fichier est trop lourd (" + (size / 1024) + " Ko). Maximum : 1 Mo.";
            }
            try (ImageInputStream in = ImageIO.createImageInputStream(file.toFile())) {
                if (in == null) {
                    return "Le fichier n'est pas une image lisible.";
                }
                Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
                if (!readers.hasNext()) {
                    return "Le fichier n'est pas une image valide (jpg ou png).";
                }
                ImageReader reader = readers.next();
                try {
                    reader.setInput(in);
                    String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                    if (!format.equals("jpeg") && !format.equals("png")) {
                        return "Seuls les formats jpg et png sont acceptés (format trouvé : " + format + ").";
                    }
                    if (reader.getWidth(0) > SlideLibrary.MAX_SIDE || reader.getHeight(0) > SlideLibrary.MAX_SIDE) {
                        return "L'image est trop grande (plus de " + SlideLibrary.MAX_SIDE + " pixels de côté).";
                    }
                    return null;
                } finally {
                    reader.dispose();
                }
            }
        } catch (IOException | RuntimeException e) {
            return "Le fichier est illisible : " + e.getMessage();
        }
    }

    /** Charge l'image. Vide si elle est refusée ou illisible : la slide est alors simplement ignorée. */
    public static Optional<BufferedImage> load(Path file) {
        if (problem(file) != null) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(ImageIO.read(file.toFile()));
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        }
    }
}