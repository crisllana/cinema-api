package com.cinema.api.screening;

import com.cinema.api.config.CinemaProperties;
import com.cinema.api.movie.Movie;
import com.cinema.api.movie.MovieNotFoundException;
import com.cinema.api.movie.MovieRepository;
import com.cinema.api.room.Room;
import com.cinema.api.room.RoomNotFoundException;
import com.cinema.api.room.RoomRepository;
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

    public ScreeningService(
            ScreeningRepository screenings,
            MovieRepository movies,
            RoomRepository rooms,
            CinemaProperties properties) {
        this.screenings = screenings;
        this.movies = movies;
        this.rooms = rooms;
        this.properties = properties;
    }

    @Transactional
    public ScreeningResponse schedule(ScreeningRequest request) {
        Movie movie =
                movies.findById(request.movieId())
                        .orElseThrow(() -> new MovieNotFoundException(request.movieId()));
        Room room =
                rooms.findById(request.roomId())
                        .orElseThrow(() -> new RoomNotFoundException(request.roomId()));

        // Screenings are scheduled to the minute; seconds would be rounded by the DATETIME column
        // and the response would no longer match what is stored
        LocalDateTime start = request.startTime().truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime end =
                start.plusMinutes(movie.getDurationMinutes() + properties.cleaningMinutes());
        if (screenings.existsOverlapping(room.getId(), start, end)) {
            throw new ScreeningOverlapsException(room.getName(), start, end);
        }
        return ScreeningResponse.from(
                screenings.save(new Screening(movie, room, start, end, request.price())));
    }
}
