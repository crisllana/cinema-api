package com.cinema.api.movie;

import static org.assertj.core.api.Assertions.assertThat;

import com.cinema.api.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class MovieRepositoryTest {

    @Autowired private MovieRepository movies;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void save_validMovie_storesItActiveWithGeneratedId() {
        Movie saved = movies.saveAndFlush(movie("Dune: Part Two"));

        Movie found = movies.findById(saved.getId()).orElseThrow();
        assertThat(found.getId()).isNotNull();
        assertThat(found.getTitle()).isEqualTo("Dune: Part Two");
        assertThat(found.getDurationMinutes()).isEqualTo(166);
        assertThat(found.isActive()).isTrue();
    }

    @Test
    void findByActiveTrueOrderByTitleAsc_mixedMovies_returnsOnlyActiveSortedByTitle() {
        movies.save(movie("Oppenheimer"));
        movies.save(movie("Barbie"));
        Movie withdrawn = movies.saveAndFlush(movie("Cats"));
        jdbc.update("UPDATE movies SET active = FALSE WHERE id = ?", withdrawn.getId());

        assertThat(movies.findByActiveTrueOrderByTitleAsc())
                .extracting(Movie::getTitle)
                .containsExactly("Barbie", "Oppenheimer");
    }

    private static Movie movie(String title) {
        return new Movie(title, "Synopsis", "Drama", 166, "12", "https://example.com/poster.jpg");
    }
}
