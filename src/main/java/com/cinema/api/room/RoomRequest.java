package com.cinema.api.room;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

// Body of POST /rooms; the name limit matches rooms.name in V3, the maximum size is configured
@RoomSizeWithinLimits
public record RoomRequest(
        @NotBlank(message = "Name is required")
                @Size(max = 50, message = "Name must be at most 50 characters")
                String name,
        // Boxed so that a missing value is null (rejected by @NotNull), not silently 0
        @NotNull(message = "Rows are required") @Positive(message = "Rows must be positive")
                Integer seatRows,
        @NotNull(message = "Seats per row are required")
                @Positive(message = "Seats per row must be positive")
                Integer seatsPerRow) {

    Room toRoom() {
        return new Room(name, seatRows, seatsPerRow);
    }
}
