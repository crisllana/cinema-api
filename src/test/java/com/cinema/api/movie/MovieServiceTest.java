package com.cinema.api.movie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;
import java.util.Optional;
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

    @Test
    void update_existingMovie_changesDataAndReturnsIt() {
        Movie dune = movie("Dune");
        when(movies.findByIdAndActiveTrue(7L)).thenReturn(Optional.of(dune));
        when(movies.saveAndFlush(dune)).thenReturn(dune);
        var changes =
                new MovieRequest(
                        "Dune: Part Two", "New synopsis", "Science fiction", 166, "12", null);

        MovieResponse response = service.update(7L, changes);

        assertThat(dune.getTitle()).isEqualTo("Dune: Part Two");
        assertThat(dune.getSynopsis()).isEqualTo("New synopsis");
        assertThat(dune.getGenre()).isEqualTo("Science fiction");
        assertThat(dune.getDurationMinutes()).isEqualTo(166);
        assertThat(response.title()).isEqualTo("Dune: Part Two");
        assertThat(response.durationMinutes()).isEqualTo(166);
    }

    @Test
    void update_unknownOrWithdrawnMovie_throwsNotFound() {
        when(movies.findByIdAndActiveTrue(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(99L, request("Dune")))
                .isInstanceOf(MovieNotFoundException.class)
                .hasMessage("Movie 99 not found");
        verify(movies, never()).saveAndFlush(any());
    }

    @Test
    void update_titleOfAnotherMovie_throwsConflictWithoutSaving() {
        Movie dune = movie("Dune");
        when(movies.findByIdAndActiveTrue(7L)).thenReturn(Optional.of(dune));
        when(movies.existsByTitleAndIdNot("Barbie", 7L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(7L, request("Barbie")))
                .isInstanceOf(MovieTitleAlreadyExistsException.class);
        assertThat(dune.getTitle()).isEqualTo("Dune");
        verify(movies, never()).saveAndFlush(any());
    }

    @Test
    void update_titleTakenConcurrently_throwsConflict() {
        Movie dune = movie("Dune");
        when(movies.findByIdAndActiveTrue(7L)).thenReturn(Optional.of(dune));
        when(movies.saveAndFlush(dune))
                .thenThrow(violation("Duplicate entry 'Barbie' for key 'movies.uk_movies_title'"));

        assertThatThrownBy(() -> service.update(7L, request("Barbie")))
                .isInstanceOf(MovieTitleAlreadyExistsException.class);
    }

    @Test
    void findById_activeMovie_returnsIt() {
        when(movies.findByIdAndActiveTrue(7L)).thenReturn(Optional.of(movie("Dune")));

        assertThat(service.findById(7L).title()).isEqualTo("Dune");
    }

    @Test
    void findById_unknownOrWithdrawnMovie_throwsNotFound() {
        when(movies.findByIdAndActiveTrue(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(MovieNotFoundException.class)
                .hasMessage("Movie 99 not found");
    }

    @Test
    void withdraw_activeMovie_marksItInactiveWithoutDeletingIt() {
        Movie dune = movie("Dune");
        when(movies.findByIdAndActiveTrue(7L)).thenReturn(Optional.of(dune));

        service.withdraw(7L);

        assertThat(dune.isActive()).isFalse();
        verify(movies).saveAndFlush(dune);
        verify(movies, never()).delete(any());
        verify(movies, never()).deleteById(any());
    }

    @Test
    void withdraw_unknownOrAlreadyWithdrawnMovie_throwsNotFound() {
        when(movies.findByIdAndActiveTrue(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.withdraw(99L)).isInstanceOf(MovieNotFoundException.class);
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
