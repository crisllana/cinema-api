package com.cinema.api.movie;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovieRepository extends JpaRepository<Movie, Long> {

    List<Movie> findByActiveTrueOrderByTitleAsc();

    // Case-insensitive, like the uk_movies_title constraint (MySQL default collation)
    boolean existsByTitle(String title);

    // Same title on a different movie (a movie may keep its own title or change its case)
    boolean existsByTitleAndIdNot(String title, Long id);

    // Withdrawn movies behave as missing
    Optional<Movie> findByIdAndActiveTrue(Long id);
}
