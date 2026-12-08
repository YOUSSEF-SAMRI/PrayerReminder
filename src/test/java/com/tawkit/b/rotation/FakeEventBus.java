package com.tawkit.b.rotation;

import com.tawkit.core.Event;
import com.tawkit.core.EventBus;
import com.tawkit.core.EventType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Faux bus de test : les handlers s'exécutent tout de suite, dans le thread du test. */
class FakeEventBus implements EventBus {

    private final Map<EventType, List<Consumer<Event>>> handlers = new EnumMap<>(EventType.class);

    @Override
    public void publish(Event event) {
        handlers.getOrDefault(event.type(), List.of()).forEach(handler -> handler.accept(event));
    }

    @Override
    public void subscribe(EventType type, Consumer<Event> handler) {
        handlers.computeIfAbsent(type, key -> new ArrayList<>()).add(handler);
    }
}