package com.cinema.api.room;

import com.cinema.api.error.UniqueConstraints;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoomService {

    // Name of the unique constraint on rooms.name in V3__create_rooms.sql
    static final String NAME_CONSTRAINT = "uk_rooms_name";

    private final RoomRepository rooms;

    public RoomService(RoomRepository rooms) {
        this.rooms = rooms;
    }

    @Transactional
    public RoomResponse create(RoomRequest request) {
        if (rooms.existsByName(request.name())) {
            throw new RoomNameAlreadyExistsException(request.name());
        }
        try {
            return RoomResponse.from(rooms.saveAndFlush(request.toRoom()));
        } catch (DataIntegrityViolationException ex) {
            // Another request created the same name between the check and the insert
            if (UniqueConstraints.isViolated(ex, NAME_CONSTRAINT)) {
                throw new RoomNameAlreadyExistsException(request.name());
            }
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> findAll() {
        return rooms.findAllByOrderByNameAsc().stream().map(RoomResponse::from).toList();
    }
}
