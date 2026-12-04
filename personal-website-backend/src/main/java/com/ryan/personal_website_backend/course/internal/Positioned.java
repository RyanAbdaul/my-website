package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.shared.BadRequestException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Something with a 1-based position among its siblings (sections, units, lessons). */
interface Positioned {

    UUID getId();

    Integer getOrderIndex();

    void setOrderIndex(Integer orderIndex);

    Comparator<Positioned> BY_POSITION = Comparator
            .comparing(Positioned::getOrderIndex, Comparator.nullsLast(Comparator.naturalOrder()));

    /** Renumbers siblings 1..n in their current order. */
    static <T extends Positioned> List<T> normalize(List<T> siblings) {
        List<T> sorted = new ArrayList<>(siblings);
        sorted.sort(BY_POSITION);
        for (int i = 0; i < sorted.size(); i++) sorted.get(i).setOrderIndex(i + 1);
        return sorted;
    }

    /** Places {@code item} at a 1-based {@code position} among {@code siblings} (null = at the end). */
    static <T extends Positioned> void insertAt(List<T> siblings, T item, Integer position) {
        List<T> ordered = new ArrayList<>(siblings);
        ordered.removeIf(sibling -> sibling.getId() != null && sibling.getId().equals(item.getId()));
        ordered.sort(BY_POSITION);
        int index = position == null ? ordered.size() : Math.max(0, Math.min(position - 1, ordered.size()));
        ordered.add(index, item);
        for (int i = 0; i < ordered.size(); i++) ordered.get(i).setOrderIndex(i + 1);
    }

    /** Applies an explicit order; {@code orderedIds} must contain exactly the ids of {@code siblings}. */
    static <T extends Positioned> void reorder(List<T> siblings, List<UUID> orderedIds) {
        Map<UUID, T> byId = siblings.stream().collect(Collectors.toMap(Positioned::getId, Function.identity()));
        if (orderedIds.size() != byId.size() || !byId.keySet().equals(new HashSet<>(orderedIds))) {
            throw new BadRequestException("The new order must list every item exactly once.");
        }
        for (int i = 0; i < orderedIds.size(); i++) byId.get(orderedIds.get(i)).setOrderIndex(i + 1);
    }
}
