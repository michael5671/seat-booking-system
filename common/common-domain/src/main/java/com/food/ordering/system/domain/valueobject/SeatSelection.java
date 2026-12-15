package com.food.ordering.system.domain.valueobject;

import java.util.Currency;
import java.util.List;
import java.util.Objects;

public final class SeatSelection {
    private SeatSelection() {}

    public static List<String> normalize(List<String> seats) {
        Objects.requireNonNull(seats, "Seats are required");
        if (seats.isEmpty() || seats.size() > 20
                || seats.stream().anyMatch(seat -> seat == null || !seat.matches("[A-Z0-9-]{1,16}"))
                || seats.stream().distinct().count() != seats.size()) {
            throw new IllegalArgumentException("Select 1 to 20 distinct seat codes");
        }
        return seats.stream().sorted().toList();
    }

    public static String currency(String value) {
        return Currency.getInstance(value).getCurrencyCode();
    }
}
