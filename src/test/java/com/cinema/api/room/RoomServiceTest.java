package com.cinema.api.room;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    @Mock private RoomRepository rooms;

    private RoomService service;

    @BeforeEach
    void setUp() {
        service = new RoomService(rooms);
    }

    @Test
    void create_validRequest_savesRoomAndReturnsIt() {
        when(rooms.saveAndFlush(any(Room.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RoomResponse response = service.create(new RoomRequest("Room 1", 10, 12));

        ArgumentCaptor<Room> saved = ArgumentCaptor.forClass(Room.class);
        verify(rooms).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getName()).isEqualTo("Room 1");
        assertThat(saved.getValue().getSeatRows()).isEqualTo(10);
        assertThat(saved.getValue().getSeatsPerRow()).isEqualTo(12);
        assertThat(response.name()).isEqualTo("Room 1");
        assertThat(response.seatRows()).isEqualTo(10);
        assertThat(response.seatsPerRow()).isEqualTo(12);
    }

    @Test
    void findAll_roomsExist_returnsThemInRepositoryOrder() {
        when(rooms.findAllByOrderByNameAsc())
                .thenReturn(List.of(new Room("IMAX", 20, 30), new Room("Room 1", 10, 12)));

        assertThat(service.findAll())
                .extracting(RoomResponse::name)
                .containsExactly("IMAX", "Room 1");
    }

    @Test
    void create_nameAlreadyExists_throwsConflictWithoutSaving() {
        when(rooms.existsByName("Room 1")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new RoomRequest("Room 1", 10, 12)))
                .isInstanceOf(RoomNameAlreadyExistsException.class)
                .hasMessage("A room named \"Room 1\" already exists");
        verify(rooms, never()).saveAndFlush(any());
    }

    @Test
    void create_nameTakenConcurrently_throwsConflict() {
        when(rooms.saveAndFlush(any(Room.class)))
                .thenThrow(violation("Duplicate entry 'Room 1' for key 'rooms.uk_rooms_name'"));

        assertThatThrownBy(() -> service.create(new RoomRequest("Room 1", 10, 12)))
                .isInstanceOf(RoomNameAlreadyExistsException.class);
    }

    @Test
    void create_otherIntegrityViolation_rethrowsIt() {
        DataIntegrityViolationException other = violation("Check constraint 'ck_rooms_size'");
        when(rooms.saveAndFlush(any(Room.class))).thenThrow(other);

        assertThatThrownBy(() -> service.create(new RoomRequest("Room 1", 10, 12))).isSameAs(other);
    }

    private static DataIntegrityViolationException violation(String databaseMessage) {
        return new DataIntegrityViolationException(
                "could not execute statement",
                new SQLIntegrityConstraintViolationException(databaseMessage));
    }
}
