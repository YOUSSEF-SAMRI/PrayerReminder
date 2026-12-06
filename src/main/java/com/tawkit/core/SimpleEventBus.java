package com.tawkit.core;

import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.function.Consumer;

public class SimpleEventBus implements EventBus {

    private final Map<EventType, List<Consumer<Event>>> handlers = new ConcurrentHashMap<>();

    // Un seul thread : ordre des événements garanti, jamais le thread Swing
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "tawkit-eventbus");
        t.setDaemon(true); // ne bloque pas la fermeture de l'application
        return t;
    });

    @Override
    public void subscribe(EventType type, Consumer<Event> handler) {
        handlers.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>()).add(handler);
    }

    @Override
    public void publish(Event event) {
        List<Consumer<Event>> list = handlers.get(event.type());
        if (list == null) return;
        executor.execute(() -> {
            for (Consumer<Event> handler : list) {
                try {
                    handler.accept(event);
                } catch (Exception e) {
                    // un handler en erreur ne doit pas bloquer les autres
                    System.err.println("EventBus: erreur dans un handler pour "
                            + event.type() + " : " + e);
                }
            }
        });
    }

    /** À appeler à la fermeture de l'application. */
    public void shutdown() {
        executor.shutdown();
    }
}