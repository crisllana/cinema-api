package com.cinema.api.room;

// Body of POST /rooms
public record RoomRequest(String name, Integer seatRows, Integer seatsPerRow) {

    Room toRoom() {
        return new Room(name, seatRows, seatsPerRow);
    }
}
