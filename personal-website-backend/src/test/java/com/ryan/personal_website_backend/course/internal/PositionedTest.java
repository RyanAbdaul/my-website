package com.ryan.personal_website_backend.course.internal;

import com.ryan.personal_website_backend.shared.BadRequestException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PositionedTest {

    static final class Item implements Positioned {
        final UUID id = UUID.randomUUID();
        Integer orderIndex;
        Item(Integer orderIndex) { this.orderIndex = orderIndex; }
        public UUID getId() { return id; }
        public Integer getOrderIndex() { return orderIndex; }
        public void setOrderIndex(Integer orderIndex) { this.orderIndex = orderIndex; }
    }

    @Test
    void insertAtPutsItemAtPositionAndRenumbers() {
        Item a = new Item(1), b = new Item(2), c = new Item(3), added = new Item(null);
        Positioned.insertAt(List.of(a, b, c), added, 2);
        assertThat(List.of(a.orderIndex, added.orderIndex, b.orderIndex, c.orderIndex)).containsExactly(1, 2, 3, 4);
    }

    @Test
    void insertAtWithoutPositionAppends() {
        Item a = new Item(1), added = new Item(null);
        Positioned.insertAt(List.of(a), added, null);
        assertThat(added.orderIndex).isEqualTo(2);
    }

    @Test
    void movingWithinSameListDoesNotDuplicate() {
        Item a = new Item(1), b = new Item(2), c = new Item(3);
        Positioned.insertAt(List.of(a, b, c), c, 1);
        assertThat(List.of(c.orderIndex, a.orderIndex, b.orderIndex)).containsExactly(1, 2, 3);
    }

    @Test
    void normalizeClosesGaps() {
        Item a = new Item(4), b = new Item(9), c = new Item(null);
        Positioned.normalize(new ArrayList<>(List.of(b, c, a)));
        assertThat(List.of(a.orderIndex, b.orderIndex, c.orderIndex)).containsExactly(1, 2, 3);
    }

    @Test
    void reorderRequiresEveryIdExactlyOnce() {
        Item a = new Item(1), b = new Item(2);
        assertThatThrownBy(() -> Positioned.reorder(List.of(a, b), List.of(a.id)))
                .isInstanceOf(BadRequestException.class);
        Positioned.reorder(List.of(a, b), List.of(b.id, a.id));
        assertThat(List.of(b.orderIndex, a.orderIndex)).containsExactly(1, 2);
    }
}
