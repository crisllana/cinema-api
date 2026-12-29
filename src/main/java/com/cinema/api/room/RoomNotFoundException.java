package com.cinema.api.room;

import com.cinema.api.error.NotFoundException;

public class RoomNotFoundException extends NotFoundException {

    private static final long serialVersionUID = 1L;

    public RoomNotFoundException(long id) {
        super("Room " + id + " not found");
    }
}
