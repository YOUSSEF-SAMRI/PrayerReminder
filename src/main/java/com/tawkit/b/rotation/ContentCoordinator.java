package com.tawkit.b.rotation;

import com.tawkit.a.model.Prayer;
import com.tawkit.b.model.ContentContext;
import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;
import com.tawkit.core.Event;
import com.tawkit.core.EventBus;
import com.tawkit.core.EventType;

import java.util.Objects;
import java.util.Optional;

/** Écoute le bus d'événements et décide quel contenu afficher ensuite. */
public class ContentCoordinator {

    private final EventBus bus;
    private final ContentRotator rotator;
    private final PrayerContextTracker tracker;
    private final Runnable onContextChanged;

    private ContentType nextNormalType = ContentType.AYAH;

    /**
     * @param onContextChanged appelé (hors du thread Swing !) quand l'adhan ou l'iqama change le contexte
     */
    public ContentCoordinator(EventBus bus, ContentRotator rotator,
                              PrayerContextTracker tracker, Runnable onContextChanged) {
        this.bus = Objects.requireNonNull(bus, "bus obligatoire");
        this.rotator = Objects.requireNonNull(rotator, "rotator obligatoire");
        this.tracker = Objects.requireNonNull(tracker, "tracker obligatoire");
        this.onContextChanged = Objects.requireNonNull(onContextChanged, "onContextChanged obligatoire");
    }

    /** S'abonne aux événements. Séparé du constructeur pour ne pas publier "this" avant la fin de la construction. */
    public void start() {
        bus.subscribe(EventType.PRAYER_TIME, this::handlePrayerTime);
        bus.subscribe(EventType.IQAMA, this::handleIqama);
    }

    private void handlePrayerTime(Event event) {
        Optional<Prayer> prayer = parsePrayer(event.prayer());
        if (prayer.isEmpty()) {
            return;                       // événement incomplet ou prière inconnue : on l'ignore
        }
        tracker.onPrayerTime(prayer.get());
        onContextChanged.run();
    }

    private void handleIqama(Event event) {
        tracker.onIqama();
        onContextChanged.run();
    }

    /** Contenu suivant : une dua si le contexte s'y prête, sinon alternance ayat / ahadith. */
    public synchronized Optional<ContentItem> chooseNext() {
        ContentContext context = tracker.currentContext();
        if (context != ContentContext.ANY) {
            Optional<ContentItem> dua = rotator.next(ContentType.DUA, context);
            if (dua.isPresent()) {
                return dua;
            }
        }

        ContentType first = nextNormalType;
        ContentType second = (first == ContentType.AYAH) ? ContentType.HADITH : ContentType.AYAH;

        Optional<ContentItem> item = rotator.next(first, ContentContext.ANY);
        if (item.isPresent()) {
            nextNormalType = second;
            return item;
        }
        item = rotator.next(second, ContentContext.ANY);
        if (item.isPresent()) {
            nextNormalType = first;
            return item;
        }
        return Optional.empty();
    }

    /** Convertit le nom reçu dans l'événement en Prayer. Vide si absent ou inconnu. */
        public static Optional<Prayer> parsePrayer(String name) {
        if (name == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(Prayer.valueOf(name));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}