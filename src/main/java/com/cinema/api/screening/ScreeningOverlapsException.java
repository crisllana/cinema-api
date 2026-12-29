package com.cinema.api.screening;

import com.cinema.api.error.ConflictException;
import java.time.LocalDateTime;

public class ScreeningOverlapsException extends ConflictException {

    private static final long serialVersionUID = 1L;

    public ScreeningOverlapsException(String roomName, LocalDateTime start, LocalDateTime end) {
        super("Room \"" + roomName + "\" already has a screening between " + start + " and " + end);
    }
}
