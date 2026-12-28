package com.cinema.api.movie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cinema.api.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class MovieRepositoryTest {

    @Autowired private MovieRepository movies;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private TestEntityManager entityManager;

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

    @Test
    void existsByTitle_sameTitleInAnyCase_returnsTrue() {
        movies.saveAndFlush(movie("Dune: Part Two"));

        assertThat(movies.existsByTitle("Dune: Part Two")).isTrue();
        assertThat(movies.existsByTitle("dune: part two")).isTrue();
        assertThat(movies.existsByTitle("Dune: Part Three")).isFalse();
    }

    @Test
    void saveAndFlush_duplicateTitle_violatesTitleConstraint() {
        movies.saveAndFlush(movie("Dune: Part Two"));

        // MovieService relies on the constraint name appearing in the database error
        assertThatThrownBy(() -> movies.saveAndFlush(movie("DUNE: PART TWO")))
                .isInstanceOf(DataIntegrityViolationException.class)
                .satisfies(
                        ex ->
                                assertThat(
                                                ((DataIntegrityViolationException) ex)
                                                        .getMostSpecificCause()
                                                        .getMessage())
                                        .contains(MovieService.TITLE_CONSTRAINT));
    }

    @Test
    void existsByTitleAndIdNot_onlyOwnMovieHasTitle_returnsFalse() {
        Movie dune = movies.saveAndFlush(movie("Dune"));
        Movie barbie = movies.saveAndFlush(movie("Barbie"));

        assertThat(movies.existsByTitleAndIdNot("Dune", dune.getId())).isFalse();
        assertThat(movies.existsByTitleAndIdNot("DUNE", dune.getId())).isFalse();
        assertThat(movies.existsByTitleAndIdNot("Dune", barbie.getId())).isTrue();
    }

    @Test
    void findByIdAndActiveTrue_withdrawnMovie_returnsEmpty() {
        Movie active = movies.saveAndFlush(movie("Dune"));
        Movie withdrawn = movies.saveAndFlush(movie("Cats"));
        jdbc.update("UPDATE movies SET active = FALSE WHERE id = ?", withdrawn.getId());

        assertThat(movies.findByIdAndActiveTrue(active.getId())).isPresent();
        assertThat(movies.findByIdAndActiveTrue(withdrawn.getId())).isEmpty();
    }

    @Test
    void withdraw_activeMovie_keepsRowButHidesItFromActiveQueries() {
        Movie dune = movies.saveAndFlush(movie("Dune"));

        dune.withdraw();
        movies.flush();
        entityManager.clear();

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM movies", Integer.class)).isEqualTo(1);
        assertThat(activeColumn(dune.getId())).isFalse();
        assertThat(movies.findByIdAndActiveTrue(dune.getId())).isEmpty();
        assertThat(movies.findByActiveTrueOrderByTitleAsc()).isEmpty();
    }

    @Test
    void saveAndFlush_eachWrite_incrementsVersion() {
        Movie dune = movies.saveAndFlush(movie("Dune"));
        assertThat(versionColumn(dune.getId())).isZero();

        dune.update("Dune: Part Two", "Synopsis", "Drama", 166, "12", null);
        movies.saveAndFlush(dune);
        assertThat(versionColumn(dune.getId())).isEqualTo(1);

        dune.withdraw();
        movies.saveAndFlush(dune);
        assertThat(versionColumn(dune.getId())).isEqualTo(2);
    }

    @Test
    void update_movieWithdrawnMeanwhile_failsAndKeepsItWithdrawn() {
        Long id = movies.saveAndFlush(movie("Dune")).getId();
        entityManager.clear();
        Movie loaded = movies.findById(id).orElseThrow();
        // A concurrent DELETE commits after this edit loaded the movie
        jdbc.update("UPDATE movies SET active = FALSE, version = version + 1 WHERE id = ?", id);

        loaded.update("Dune: Part Two", "Synopsis", "Drama", 166, "12", null);

        assertThatThrownBy(() -> movies.saveAndFlush(loaded))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        assertThat(activeColumn(id)).isFalse();
    }

    @Test
    void withdraw_movieEditedMeanwhile_failsAndKeepsTheEdit() {
        Long id = movies.saveAndFlush(movie("Dune")).getId();
        entityManager.clear();
        Movie loaded = movies.findById(id).orElseThrow();
        // A concurrent PUT commits after this DELETE loaded the movie
        jdbc.update(
                "UPDATE movies SET title = 'Dune: Part Two', version = version + 1 WHERE id = ?",
                id);

        loaded.withdraw();

        assertThatThrownBy(() -> movies.saveAndFlush(loaded))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        assertThat(activeColumn(id)).isTrue();
    }

    private Long versionColumn(Long id) {
        return jdbc.queryForObject("SELECT version FROM movies WHERE id = ?", Long.class, id);
    }

    private Boolean activeColumn(Long id) {
        return jdbc.queryForObject("SELECT active FROM movies WHERE id = ?", Boolean.class, id);
    }

    private static Movie movie(String title) {
        return new Movie(title, "Synopsis", "Drama", 166, "12", "https://example.com/poster.jpg");
    }
}
