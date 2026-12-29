package com.cinema.api.room;

public record RoomResponse(Long id, String name, int seatRows, int seatsPerRow) {

    static RoomResponse from(Room room) {
        return new RoomResponse(
                room.getId(), room.getName(), room.getSeatRows(), room.getSeatsPerRow());
    }
}
