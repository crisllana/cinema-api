package com.cinema.api.screening;

import com.cinema.api.config.CinemaProperties;
import com.cinema.api.movie.Movie;
import com.cinema.api.movie.MovieNotFoundException;
import com.cinema.api.movie.MovieRepository;
import com.cinema.api.room.Room;
import com.cinema.api.room.RoomNotFoundException;
import com.cinema.api.room.RoomRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScreeningService {

    private final ScreeningRepository screenings;
    private final MovieRepository movies;
    private final RoomRepository rooms;
    private final CinemaProperties properties;
    private final Clock clock;

    public ScreeningService(
            ScreeningRepository screenings,
            MovieRepository movies,
            RoomRepository rooms,
            CinemaProperties properties,
            Clock clock) {
        this.screenings = screenings;
        this.movies = movies;
        this.rooms = rooms;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public ScreeningResponse schedule(ScreeningRequest request) {
        Movie movie =
                movies.findById(request.movieId())
                        .orElseThrow(() -> new MovieNotFoundException(request.movieId()));
        // A withdrawn movie still exists (so not 404), but it can no longer be scheduled
        if (!movie.isActive()) {
            throw new MovieNotSchedulableException(request.movieId());
        }
        Room room =
                rooms.findById(request.roomId())
                        .orElseThrow(() -> new RoomNotFoundException(request.roomId()));

        // Screenings are scheduled to the minute; seconds would be rounded by the DATETIME column
        // and the response would no longer match what is stored
        LocalDateTime start = request.startTime().truncatedTo(ChronoUnit.MINUTES);
        // The Clock is in the cinema time zone, like the start times
        if (start.isBefore(LocalDateTime.now(clock).truncatedTo(ChronoUnit.MINUTES))) {
            throw new ScreeningInThePastException(start);
        }
        LocalDateTime end =
                start.plusMinutes(movie.getDurationMinutes() + properties.cleaningMinutes());
        if (screenings.existsOverlapping(room.getId(), start, end)) {
            throw new ScreeningOverlapsException(room.getName(), start, end);
        }
        return ScreeningResponse.from(
                screenings.save(new Screening(movie, room, start, end, request.price())));
    }

    @Transactional(readOnly = true)
    public ScreeningResponse findById(long id) {
        return screenings
                .findById(id)
                .map(ScreeningResponse::from)
                .orElseThrow(() -> new ScreeningNotFoundException(id));
    }
}
