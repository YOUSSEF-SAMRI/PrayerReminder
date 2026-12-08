package com.tawkit.core;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Bus synchrone pour les tests : publish() appelle directement les abonnés. */
class SyncEventBus implements EventBus {

    private final Map<EventType, List<Consumer<Event>>> handlers = new EnumMap<>(EventType.class);

    @Override
    public void publish(Event event) {
        handlers.getOrDefault(event.type(), List.of()).forEach(h -> h.accept(event));
    }

    @Override
    public void subscribe(EventType type, Consumer<Event> handler) {
        handlers.computeIfAbsent(type, t -> new ArrayList<>()).add(handler);
    }
}