package com.cinema.api.screening;

import com.cinema.api.error.NotFoundException;

public class ScreeningNotFoundException extends NotFoundException {

    private static final long serialVersionUID = 1L;

    public ScreeningNotFoundException(long id) {
        super("Screening " + id + " not found");
    }
}
