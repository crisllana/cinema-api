package com.cinema.api.movie;

public record MovieResponse(
        Long id,
        String title,
        String synopsis,
        String genre,
        int durationMinutes,
        String ageRating,
        String posterUrl,
        boolean active) {

    static MovieResponse from(Movie movie) {
        return new MovieResponse(
                movie.getId(),
                movie.getTitle(),
                movie.getSynopsis(),
                movie.getGenre(),
                movie.getDurationMinutes(),
                movie.getAgeRating(),
                movie.getPosterUrl(),
                movie.isActive());
    }
}
