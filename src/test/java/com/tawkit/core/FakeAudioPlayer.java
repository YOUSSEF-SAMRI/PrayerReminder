package com.tawkit.core;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Faux lecteur pour les tests : ne fait aucun bruit, note chaque appel dans l'ordre. */
class FakeAudioPlayer implements AudioPlayer {

    final List<String> calls = new ArrayList<>();
    /** Si non nul, {@link #play} lève cette exception (simule un fichier illisible). */
    IOException failure;

    @Override
    public void play(Path file, int volumePercent) throws IOException {
        if (failure != null) {
            throw failure;
        }
        calls.add("play " + file.getFileName() + " @" + volumePercent);
    }

    @Override
    public void stop() {
        calls.add("stop");
    }
}