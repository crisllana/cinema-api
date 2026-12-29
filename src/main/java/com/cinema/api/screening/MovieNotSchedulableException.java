package com.cinema.api.screening;

import com.cinema.api.error.BusinessRuleException;

// The movie exists but has been withdrawn from the catalogue
public class MovieNotSchedulableException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    public MovieNotSchedulableException(long movieId) {
        super("Movie " + movieId + " has been withdrawn and cannot be scheduled");
    }
}
