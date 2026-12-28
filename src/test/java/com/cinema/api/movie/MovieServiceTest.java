package com.cinema.api.movie;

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
class MovieServiceTest {

    @Mock private MovieRepository movies;

    private MovieService service;

    @BeforeEach
    void setUp() {
        service = new MovieService(movies);
    }

    @Test
    void create_validRequest_savesActiveMovieAndReturnsIt() {
        when(movies.saveAndFlush(any(Movie.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        var request =
                new MovieRequest(
                        "Dune: Part Two",
                        "Paul Atreides unites with the Fremen.",
                        "Science fiction",
                        166,
                        "12",
                        "https://example.com/dune2.jpg");

        MovieResponse response = service.create(request);

        ArgumentCaptor<Movie> saved = ArgumentCaptor.forClass(Movie.class);
        verify(movies).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getTitle()).isEqualTo("Dune: Part Two");
        assertThat(saved.getValue().isActive()).isTrue();
        assertThat(response.title()).isEqualTo("Dune: Part Two");
        assertThat(response.durationMinutes()).isEqualTo(166);
        assertThat(response.active()).isTrue();
    }

    @Test
    void findActive_activeMoviesExist_returnsThemInRepositoryOrder() {
        when(movies.findByActiveTrueOrderByTitleAsc())
                .thenReturn(List.of(movie("Barbie"), movie("Oppenheimer")));

        assertThat(service.findActive())
                .extracting(MovieResponse::title)
                .containsExactly("Barbie", "Oppenheimer");
    }

    private static Movie movie(String title) {
        return new Movie(title, null, "Drama", 120, "12", null);
    }

    @Test
    void create_titleAlreadyExists_throwsConflictWithoutSaving() {
        when(movies.existsByTitle("Dune: Part Two")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request("Dune: Part Two")))
                .isInstanceOf(MovieTitleAlreadyExistsException.class)
                .hasMessage("A movie titled \"Dune: Part Two\" already exists");
        verify(movies, never()).saveAndFlush(any());
    }

    @Test
    void create_titleTakenConcurrently_throwsConflict() {
        when(movies.saveAndFlush(any(Movie.class)))
                .thenThrow(
                        violation(
                                "Duplicate entry 'Dune: Part Two' for key"
                                        + " 'movies.uk_movies_title'"));

        assertThatThrownBy(() -> service.create(request("Dune: Part Two")))
                .isInstanceOf(MovieTitleAlreadyExistsException.class);
    }

    @Test
    void create_otherIntegrityViolation_rethrowsIt() {
        DataIntegrityViolationException other = violation("Column 'genre' cannot be null");
        when(movies.saveAndFlush(any(Movie.class))).thenThrow(other);

        assertThatThrownBy(() -> service.create(request("Dune: Part Two"))).isSameAs(other);
    }

    private static MovieRequest request(String title) {
        return new MovieRequest(title, null, "Science fiction", 166, "12", null);
    }

    private static DataIntegrityViolationException violation(String databaseMessage) {
        return new DataIntegrityViolationException(
                "could not execute statement",
                new SQLIntegrityConstraintViolationException(databaseMessage));
    }
}
