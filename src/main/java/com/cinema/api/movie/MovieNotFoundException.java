package com.cinema.api.movie;

import com.cinema.api.error.NotFoundException;

public class MovieNotFoundException extends NotFoundException {

    private static final long serialVersionUID = 1L;

    public MovieNotFoundException(long id) {
        super("Movie " + id + " not found");
    }
}
