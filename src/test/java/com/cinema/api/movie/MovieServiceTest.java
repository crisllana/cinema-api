package com.cinema.api.movie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
        when(movies.save(any(Movie.class))).thenAnswer(invocation -> invocation.getArgument(0));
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
        verify(movies).save(saved.capture());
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
}
