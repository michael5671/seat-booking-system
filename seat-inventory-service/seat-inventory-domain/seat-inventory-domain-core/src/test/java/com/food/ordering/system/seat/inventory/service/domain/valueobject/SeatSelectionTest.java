package com.food.ordering.system.seat.inventory.service.domain.valueobject;

import com.food.ordering.system.domain.valueobject.SeatSelection;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SeatSelectionTest {
    @Test
    void usesTheSameLockOrderForDifferentRequestOrders() {
        assertEquals(List.of("A12", "A13"), SeatSelection.normalize(List.of("A13", "A12")));
    }

    @Test
    void rejectsDuplicateSeatsAndInvalidSeatCodes() {
        assertThrows(IllegalArgumentException.class, () -> SeatSelection.normalize(List.of("A12", "A12")));
        assertThrows(IllegalArgumentException.class, () -> SeatSelection.normalize(List.of("A12,A13")));
    }
}
