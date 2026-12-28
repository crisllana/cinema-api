package com.cinema.api.movie;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

// Body of POST /movies (and of PUT /movies/{id} later); limits match the columns in V1
public record MovieRequest(
        @NotBlank(message = "Title is required")
                @Size(max = 200, message = "Title must be at most 200 characters")
                String title,
        @Size(max = 5000, message = "Synopsis must be at most 5000 characters") String synopsis,
        @NotBlank(message = "Genre is required")
                @Size(max = 50, message = "Genre must be at most 50 characters")
                String genre,
        // Boxed so that a missing duration is null (rejected by @NotNull), not silently 0
        @NotNull(message = "Duration is required") @Positive(message = "Duration must be positive")
                Integer durationMinutes,
        @NotBlank(message = "Age rating is required")
                @Size(max = 10, message = "Age rating must be at most 10 characters")
                String ageRating,
        @Size(max = 500, message = "Poster URL must be at most 500 characters") String posterUrl) {

    Movie toMovie() {
        return new Movie(title, synopsis, genre, durationMinutes, ageRating, posterUrl);
    }

    void applyTo(Movie movie) {
        movie.setTitle(title);
        movie.setSynopsis(synopsis);
        movie.setGenre(genre);
        movie.setDurationMinutes(durationMinutes);
        movie.setAgeRating(ageRating);
        movie.setPosterUrl(posterUrl);
    }
}
