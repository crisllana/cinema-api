package com.cinema.api.screening;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cinema.api.TestcontainersConfiguration;
import com.cinema.api.movie.Movie;
import com.cinema.api.movie.MovieRepository;
import com.cinema.api.room.Room;
import com.cinema.api.room.RoomRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class ScreeningRepositoryTest {

    // An existing screening in room 1 from 20:00 to 22:00
    private static final LocalDateTime EIGHT_PM = LocalDateTime.of(2026, 12, 20, 20, 0);
    private static final LocalDateTime TEN_PM = LocalDateTime.of(2026, 12, 20, 22, 0);

    @Autowired private ScreeningRepository screenings;
    @Autowired private MovieRepository movies;
    @Autowired private RoomRepository rooms;
    @Autowired private TestEntityManager entityManager;

    private Movie movie;
    private Room room1;
    private Room room2;

    @BeforeEach
    void setUp() {
        movie = movies.save(new Movie("Dune", null, "Science fiction", 105, "12", null));
        room1 = rooms.save(new Room("Room 1", 10, 12));
        room2 = rooms.save(new Room("Room 2", 8, 10));
        screenings.saveAndFlush(
                new Screening(movie, room1, EIGHT_PM, TEN_PM, new BigDecimal("8.50")));
    }

    @Test
    void saveAndFlush_validScreening_storesTimesAndExactPrice() {
        Screening saved =
                screenings.saveAndFlush(
                        new Screening(
                                movie,
                                room2,
                                EIGHT_PM,
                                TEN_PM.plusMinutes(5),
                                new BigDecimal("9.95")));
        entityManager.clear();

        Screening found = screenings.findById(saved.getId()).orElseThrow();
        assertThat(found.getStartTime()).isEqualTo(EIGHT_PM);
        assertThat(found.getEndTime()).isEqualTo(TEN_PM.plusMinutes(5));
        assertThat(found.getPrice()).isEqualByComparingTo("9.95");
        assertThat(found.getMovie().getTitle()).isEqualTo("Dune");
        assertThat(found.getRoom().getName()).isEqualTo("Room 2");
    }

    @Test
    void existsOverlapping_windowsThatShareTimeInTheSameRoom_returnTrue() {
        // starts during it, ends during it, inside it, around it, same window
        assertThat(overlaps(room1, at(21, 0), at(23, 0))).isTrue();
        assertThat(overlaps(room1, at(19, 0), at(20, 30))).isTrue();
        assertThat(overlaps(room1, at(20, 30), at(21, 30))).isTrue();
        assertThat(overlaps(room1, at(19, 0), at(23, 0))).isTrue();
        assertThat(overlaps(room1, EIGHT_PM, TEN_PM)).isTrue();
    }

    @Test
    void existsOverlapping_backToBackScreenings_returnFalse() {
        // ends exactly when the existing one starts, starts exactly when it ends
        assertThat(overlaps(room1, at(18, 0), EIGHT_PM)).isFalse();
        assertThat(overlaps(room1, TEN_PM, at(23, 59))).isFalse();
    }

    @Test
    void existsOverlapping_sameTimeInAnotherRoom_returnsFalse() {
        assertThat(overlaps(room2, EIGHT_PM, TEN_PM)).isFalse();
    }

    @Test
    void saveAndFlush_endBeforeStart_isRejectedByTheDatabase() {
        assertThatThrownBy(
                        () ->
                                screenings.saveAndFlush(
                                        new Screening(
                                                movie,
                                                room2,
                                                TEN_PM,
                                                EIGHT_PM,
                                                new BigDecimal("8.50"))))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void findByIdForUpdate_existingRoom_returnsIt() {
        assertThat(rooms.findByIdForUpdate(room1.getId()))
                .get()
                .extracting(Room::getName)
                .isEqualTo("Room 1");
    }

    private boolean overlaps(Room room, LocalDateTime start, LocalDateTime end) {
        return screenings.existsOverlapping(room.getId(), start, end);
    }

    private static LocalDateTime at(int hour, int minute) {
        return LocalDateTime.of(2026, 12, 20, hour, minute);
    }
}
