package com.tawkit.b.adhkar;

import com.tawkit.b.model.ContentContext;
import com.tawkit.b.model.ContentItem;
import com.tawkit.b.model.ContentType;
import com.tawkit.b.storage.ContentRepository;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Déroulé des adhkar : quelle étape et quel compteur afficher après un temps écoulé donné. */
public final class AdhkarPlan {

    /** Ce qu'il faut afficher à un instant donné (repetitions vaut 0 s'il n'y a pas de compteur). */
    public record Frame(int stepIndex, int stepCount, ContentItem item, int count, int repetitions) { }

    private final List<ContentItem> steps;
    private final long stepMs;

    public AdhkarPlan(List<ContentItem> steps, Duration total) {
        Objects.requireNonNull(steps, "steps obligatoire");
        Objects.requireNonNull(total, "total obligatoire");
        if (steps.isEmpty()) {
            throw new IllegalArgumentException("au moins une étape est nécessaire");
        }
        if (total.isZero() || total.isNegative()) {
            throw new IllegalArgumentException("la durée totale doit être positive");
        }
        this.steps = List.copyOf(steps);
        this.stepMs = total.toMillis() / this.steps.size();
        if (stepMs <= 0) {
            throw new IllegalArgumentException("durée trop courte pour " + steps.size() + " étapes");
        }
    }

    /** Étapes = contenus DHIKR actifs du contexte demandé, dans l'ordre de la liste. Vide s'il n'y en a aucun. */
    public static Optional<AdhkarPlan> create(ContentRepository repository, ContentContext context, Duration total) {
        List<ContentItem> steps = new ArrayList<>();
        for (ContentItem item : repository.findActiveByType(ContentType.DHIKR)) {
            if (item.getContext() == context) {
                steps.add(item);
            }
        }
        return steps.isEmpty() ? Optional.empty() : Optional.of(new AdhkarPlan(steps, total));
    }

    /** Vide quand tout le temps est écoulé : l'écran doit se fermer. */
    public Optional<Frame> frameAt(Duration elapsed) {
        long ms = Math.max(0L, elapsed.toMillis());
        if (ms >= stepMs * steps.size()) {
            return Optional.empty();
        }
        int index = (int) (ms / stepMs);
        ContentItem item = steps.get(index);
        int repetitions = (item.getRepetitions() == null) ? 0 : Math.max(0, item.getRepetitions());
        int count = 0;
        if (repetitions > 0) {
            long inStep = ms - index * stepMs;
            count = (int) Math.min(repetitions, 1 + inStep * repetitions / stepMs);
        }
        return Optional.of(new Frame(index, steps.size(), item, count, repetitions));
    }
}