package com.cinema.api.movie;

import com.cinema.api.error.ConflictException;

public class MovieTitleAlreadyExistsException extends ConflictException {

    private static final long serialVersionUID = 1L;

    public MovieTitleAlreadyExistsException(String title) {
        super("A movie titled \"" + title + "\" already exists");
    }
}
