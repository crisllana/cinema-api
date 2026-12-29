package com.cinema.api.screening;

import com.cinema.api.movie.Movie;
import com.cinema.api.room.Room;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ScreeningResponse(
        Long id,
        MovieSummary movie,
        RoomSummary room,
        LocalDateTime startTime,
        LocalDateTime endTime,
        BigDecimal price) {

    public record MovieSummary(Long id, String title, int durationMinutes) {

        static MovieSummary from(Movie movie) {
            return new MovieSummary(movie.getId(), movie.getTitle(), movie.getDurationMinutes());
        }
    }

    public record RoomSummary(Long id, String name) {

        static RoomSummary from(Room room) {
            return new RoomSummary(room.getId(), room.getName());
        }
    }

    // Reads the lazy movie and room, so call it inside the service transaction
    static ScreeningResponse from(Screening screening) {
        return new ScreeningResponse(
                screening.getId(),
                MovieSummary.from(screening.getMovie()),
                RoomSummary.from(screening.getRoom()),
                screening.getStartTime(),
                screening.getEndTime(),
                screening.getPrice());
    }
}
