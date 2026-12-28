package com.cinema.api.room;

import com.cinema.api.error.ConflictException;

public class RoomNameAlreadyExistsException extends ConflictException {

    private static final long serialVersionUID = 1L;

    public RoomNameAlreadyExistsException(String name) {
        super("A room named \"" + name + "\" already exists");
    }
}
