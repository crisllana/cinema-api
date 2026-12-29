package com.cinema.api.screening;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.cinema.api.config.CinemaProperties;
import com.cinema.api.movie.Movie;
import com.cinema.api.movie.MovieNotFoundException;
import com.cinema.api.movie.MovieRepository;
import com.cinema.api.room.Room;
import com.cinema.api.room.RoomNotFoundException;
import com.cinema.api.room.RoomRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ScreeningServiceTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 20, 20, 30);
    // Cleaning time 15 minutes
    private static final CinemaProperties PROPERTIES =
            new CinemaProperties(ZoneId.of("Europe/Madrid"), 30, 40, 15);

    @Mock private ScreeningRepository screenings;
    @Mock private MovieRepository movies;
    @Mock private RoomRepository rooms;

    private ScreeningService service;
    private final Movie dune =
            new Movie("Dune: Part Two", null, "Science fiction", 166, "12", null);
    private final Room room1 = new Room("Room 1", 10, 12);

    @BeforeEach
    void setUp() {
        service = new ScreeningService(screenings, movies, rooms, PROPERTIES);
    }

    @Test
    void schedule_validScreening_endsAfterDurationPlusCleaningTime() {
        givenMovieAndRoom();
        when(screenings.save(any(Screening.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ScreeningResponse response = service.schedule(request());

        // 20:30 + 166 min + 15 min cleaning = 23:31
        LocalDateTime expectedEnd = LocalDateTime.of(2026, 12, 20, 23, 31);
        ArgumentCaptor<Screening> saved = ArgumentCaptor.forClass(Screening.class);
        verify(screenings).save(saved.capture());
        assertThat(saved.getValue().getStartTime()).isEqualTo(START);
        assertThat(saved.getValue().getEndTime()).isEqualTo(expectedEnd);
        assertThat(saved.getValue().getPrice()).isEqualByComparingTo("8.50");
        assertThat(response.endTime()).isEqualTo(expectedEnd);
        assertThat(response.movie().title()).isEqualTo("Dune: Part Two");
        assertThat(response.room().name()).isEqualTo("Room 1");
    }

    @Test
    void schedule_differentCleaningTime_usesTheConfiguredOne() {
        service =
                new ScreeningService(
                        screenings,
                        movies,
                        rooms,
                        new CinemaProperties(ZoneId.of("Europe/Madrid"), 30, 40, 30));
        givenMovieAndRoom();
        when(screenings.save(any(Screening.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // 20:30 + 166 min + 30 min cleaning = 23:46
        assertThat(service.schedule(request()).endTime())
                .isEqualTo(LocalDateTime.of(2026, 12, 20, 23, 46));
    }

    @Test
    void schedule_startWithSeconds_isTruncatedToTheMinute() {
        givenMovieAndRoom();
        when(screenings.save(any(Screening.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        var request =
                new ScreeningRequest(7L, 1L, START.plusSeconds(59).plusNanos(700_000_000), null);

        ScreeningResponse response = service.schedule(request);

        assertThat(response.startTime()).isEqualTo(START);
        assertThat(response.endTime()).isEqualTo(LocalDateTime.of(2026, 12, 20, 23, 31));
    }

    @Test
    void schedule_overlapsAnotherScreeningInTheRoom_throwsConflictWithoutSaving() {
        givenMovieAndRoom();
        when(screenings.existsOverlapping(any(), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> service.schedule(request()))
                .isInstanceOf(ScreeningOverlapsException.class)
                .hasMessage(
                        "Room \"Room 1\" already has a screening between 2026-12-20T20:30 and"
                                + " 2026-12-20T23:31");
        verify(screenings, never()).save(any());
    }

    @Test
    void schedule_checksOverlapForTheWholeWindowIncludingCleaning() {
        givenMovieAndRoom();
        when(screenings.save(any(Screening.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.schedule(request());

        // Back-to-back is allowed by the query itself (start < otherEnd AND end > otherStart);
        // the service must ask about exactly [start, end) with cleaning included
        verify(screenings)
                .existsOverlapping(room1.getId(), START, LocalDateTime.of(2026, 12, 20, 23, 31));
    }

    @Test
    void schedule_locksTheRoomBeforeCheckingOverlaps() {
        givenMovieAndRoom();
        when(screenings.save(any(Screening.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.schedule(request());

        var order = inOrder(rooms, screenings);
        order.verify(rooms).findByIdForUpdate(1L);
        order.verify(screenings).existsOverlapping(any(), any(), any());
    }

    @Test
    void schedule_unknownMovie_throwsNotFound() {
        when(movies.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.schedule(request()))
                .isInstanceOf(MovieNotFoundException.class)
                .hasMessage("Movie 7 not found");
        verify(screenings, never()).save(any());
    }

    @Test
    void schedule_unknownRoom_throwsNotFound() {
        when(movies.findById(7L)).thenReturn(Optional.of(dune));
        when(rooms.findByIdForUpdate(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.schedule(request()))
                .isInstanceOf(RoomNotFoundException.class)
                .hasMessage("Room 1 not found");
        verify(screenings, never()).save(any());
    }

    private void givenMovieAndRoom() {
        when(movies.findById(7L)).thenReturn(Optional.of(dune));
        when(rooms.findByIdForUpdate(1L)).thenReturn(Optional.of(room1));
    }

    private static ScreeningRequest request() {
        return new ScreeningRequest(7L, 1L, START, new BigDecimal("8.50"));
    }
}
