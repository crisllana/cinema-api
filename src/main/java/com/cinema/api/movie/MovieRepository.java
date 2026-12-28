package com.cinema.api.movie;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovieRepository extends JpaRepository<Movie, Long> {

    List<Movie> findByActiveTrueOrderByTitleAsc();

    // Case-insensitive, like the uk_movies_title constraint (MySQL default collation)
    boolean existsByTitle(String title);
}
