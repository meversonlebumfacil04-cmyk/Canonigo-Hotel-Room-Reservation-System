package com.scc.model;

import java.util.List;

/** One hotel room reservation. Status flow: BOOKED -> CHECKED_IN -> CHECKED_OUT (or BOOKED -> CANCELLED). */
public record Reservation(int id, String guestName, String roomType, int nights,
                          double totalAmount, String status, int createdBy, String createdAt) {

    /** Statuses this reservation is allowed to move to next. */
    public List<String> allowedNextStatuses() {
        return switch (status) {
            case "BOOKED" -> List.of("CHECKED_IN", "CANCELLED");
            case "CHECKED_IN" -> List.of("CHECKED_OUT");
            default -> List.of(); // CHECKED_OUT and CANCELLED are final
        };
    }
}
