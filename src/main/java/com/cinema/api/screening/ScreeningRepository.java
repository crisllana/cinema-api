package com.cinema.api.screening;

import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ScreeningRepository extends JpaRepository<Screening, Long> {

    // Two time windows overlap when each starts before the other ends; a screening that starts
    // exactly when another ends (back-to-back) does not overlap
    @Query(
            """
            select count(s) > 0 from Screening s
            where s.room.id = :roomId and s.startTime < :end and s.endTime > :start
            """)
    boolean existsOverlapping(
            @Param("roomId") Long roomId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);
}
