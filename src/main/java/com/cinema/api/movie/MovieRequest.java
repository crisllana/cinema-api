package com.cinema.api.movie;

// Body of POST /movies (and of PUT /movies/{id} later)
public record MovieRequest(
        String title,
        String synopsis,
        String genre,
        // Boxed so that a missing duration is null (rejected by validation), not silently 0
        Integer durationMinutes,
        String ageRating,
        String posterUrl) {

    Movie toMovie() {
        return new Movie(title, synopsis, genre, durationMinutes, ageRating, posterUrl);
    }
}
