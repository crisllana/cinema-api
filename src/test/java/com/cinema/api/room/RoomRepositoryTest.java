package com.cinema.api.room;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cinema.api.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class RoomRepositoryTest {

    @Autowired private RoomRepository rooms;

    @Test
    void saveAndFlush_validRoom_storesItWithGeneratedId() {
        Room saved = rooms.saveAndFlush(new Room("Room 1", 10, 12));

        Room found = rooms.findById(saved.getId()).orElseThrow();
        assertThat(found.getName()).isEqualTo("Room 1");
        assertThat(found.getSeatRows()).isEqualTo(10);
        assertThat(found.getSeatsPerRow()).isEqualTo(12);
    }

    @Test
    void findAllByOrderByNameAsc_severalRooms_returnsThemSortedByName() {
        rooms.save(new Room("Room 2", 8, 10));
        rooms.save(new Room("IMAX", 20, 30));
        rooms.saveAndFlush(new Room("Room 1", 10, 12));

        assertThat(rooms.findAllByOrderByNameAsc())
                .extracting(Room::getName)
                .containsExactly("IMAX", "Room 1", "Room 2");
    }

    @Test
    void existsByName_sameNameInAnyCase_returnsTrue() {
        rooms.saveAndFlush(new Room("Room 1", 10, 12));

        assertThat(rooms.existsByName("Room 1")).isTrue();
        assertThat(rooms.existsByName("ROOM 1")).isTrue();
        assertThat(rooms.existsByName("Room 2")).isFalse();
    }

    @Test
    void saveAndFlush_duplicateName_violatesNameConstraint() {
        rooms.saveAndFlush(new Room("Room 1", 10, 12));

        // RoomService relies on the constraint name appearing in the database error
        assertThatThrownBy(() -> rooms.saveAndFlush(new Room("room 1", 5, 5)))
                .isInstanceOfSatisfying(
                        DataIntegrityViolationException.class,
                        ex ->
                                assertThat(ex.getMostSpecificCause().getMessage())
                                        .contains("uk_rooms_name"));
    }

    @Test
    void saveAndFlush_zeroRows_isRejectedByTheDatabase() {
        assertThatThrownBy(() -> rooms.saveAndFlush(new Room("Room 1", 0, 12)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
