package com.cinema.api.room;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomRepository extends JpaRepository<Room, Long> {

    List<Room> findAllByOrderByNameAsc();

    // Case-insensitive, like the uk_rooms_name constraint (MySQL default collation)
    boolean existsByName(String name);
}
