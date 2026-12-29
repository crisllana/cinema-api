package com.cinema.api.room;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoomRepository extends JpaRepository<Room, Long> {

    List<Room> findAllByOrderByNameAsc();

    // Case-insensitive, like the uk_rooms_name constraint (MySQL default collation)
    boolean existsByName(String name);

    // SELECT ... FOR UPDATE: scheduling a screening locks its room until the transaction ends,
    // so two requests for the same room check for overlaps one after the other
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Room r where r.id = :id")
    Optional<Room> findByIdForUpdate(@Param("id") Long id);
}
