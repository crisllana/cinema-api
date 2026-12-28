package com.cinema.api.movie;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cinema.api.FixedClockConfiguration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(MovieController.class)
@Import(FixedClockConfiguration.class)
class MovieControllerTest {

    private static final MovieResponse DUNE =
            new MovieResponse(
                    7L,
                    "Dune: Part Two",
                    "Paul Atreides unites with the Fremen.",
                    "Science fiction",
                    166,
                    "12",
                    "https://example.com/dune2.jpg",
                    true);

    @Autowired private MockMvc mockMvc;
    @MockitoBean private MovieService movieService;

    @Test
    void create_validMovie_returns201WithLocationAndBody() throws Exception {
        when(movieService.create(any(MovieRequest.class))).thenReturn(DUNE);

        mockMvc.perform(
                        post("/movies")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {
                                          "title": "Dune: Part Two",
                                          "synopsis": "Paul Atreides unites with the Fremen.",
                                          "genre": "Science fiction",
                                          "durationMinutes": 166,
                                          "ageRating": "12",
                                          "posterUrl": "https://example.com/dune2.jpg"
                                        }
                                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/movies/7"))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.title").value("Dune: Part Two"))
                .andExpect(jsonPath("$.durationMinutes").value(166))
                .andExpect(jsonPath("$.ageRating").value("12"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void findActive_moviesExist_returns200WithList() throws Exception {
        when(movieService.findActive()).thenReturn(List.of(DUNE));

        mockMvc.perform(get("/movies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].title").value("Dune: Part Two"));
    }

    @Test
    void findActive_noMovies_returns200WithEmptyArray() throws Exception {
        when(movieService.findActive()).thenReturn(List.of());

        mockMvc.perform(get("/movies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void create_emptyTitle_returns400WithTitleError() throws Exception {
        postMovie(validMovieJson().replace("\"Dune: Part Two\"", "\"  \""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid input data"))
                .andExpect(jsonPath("$.details.title").value("Title is required"));
        verifyNoInteractions(movieService);
    }

    @Test
    void create_durationZero_returns400WithDurationError() throws Exception {
        postMovie(validMovieJson().replace("166", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.details.durationMinutes").value("Duration must be positive"));
        verifyNoInteractions(movieService);
    }

    @Test
    void create_negativeDuration_returns400WithDurationError() throws Exception {
        postMovie(validMovieJson().replace("166", "-90"))
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.details.durationMinutes").value("Duration must be positive"));
        verifyNoInteractions(movieService);
    }

    @Test
    void create_titleTooLong_returns400WithTitleError() throws Exception {
        postMovie(validMovieJson().replace("Dune: Part Two", "x".repeat(201)))
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.details.title").value("Title must be at most 200 characters"));
        verifyNoInteractions(movieService);
    }

    @Test
    void create_emptyBody_returns400WithEveryRequiredField() throws Exception {
        postMovie("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.title").value("Title is required"))
                .andExpect(jsonPath("$.details.genre").value("Genre is required"))
                .andExpect(jsonPath("$.details.durationMinutes").value("Duration is required"))
                .andExpect(jsonPath("$.details.ageRating").value("Age rating is required"))
                .andExpect(jsonPath("$.details.synopsis").doesNotExist())
                .andExpect(jsonPath("$.details.posterUrl").doesNotExist());
        verifyNoInteractions(movieService);
    }

    @Test
    void create_withoutOptionalFields_returns201() throws Exception {
        when(movieService.create(any(MovieRequest.class))).thenReturn(DUNE);

        postMovie(
                        """
                        {"title": "Dune: Part Two", "genre": "Science fiction",
                         "durationMinutes": 166, "ageRating": "12"}
                        """)
                .andExpect(status().isCreated());
    }

    @Test
    void create_duplicateTitle_returns409WithMessage() throws Exception {
        when(movieService.create(any(MovieRequest.class)))
                .thenThrow(new MovieTitleAlreadyExistsException("Dune: Part Two"));

        postMovie(validMovieJson())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(
                        jsonPath("$.message")
                                .value("A movie titled \"Dune: Part Two\" already exists"));
    }

    @Test
    void update_validMovie_returns200WithUpdatedMovie() throws Exception {
        when(movieService.update(eq(7L), any(MovieRequest.class))).thenReturn(DUNE);

        putMovie(7, validMovieJson())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.title").value("Dune: Part Two"))
                .andExpect(jsonPath("$.durationMinutes").value(166));
    }

    @Test
    void update_unknownMovie_returns404WithMessage() throws Exception {
        when(movieService.update(eq(99L), any(MovieRequest.class)))
                .thenThrow(new MovieNotFoundException(99));

        putMovie(99, validMovieJson())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Movie 99 not found"))
                .andExpect(jsonPath("$.path").value("/movies/99"));
    }

    @Test
    void update_invalidBody_returns400WithoutCallingService() throws Exception {
        putMovie(7, validMovieJson().replace("166", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.details.durationMinutes").value("Duration must be positive"));
        verifyNoInteractions(movieService);
    }

    @Test
    void update_titleOfAnotherMovie_returns409() throws Exception {
        when(movieService.update(eq(7L), any(MovieRequest.class)))
                .thenThrow(new MovieTitleAlreadyExistsException("Dune: Part Two"));

        putMovie(7, validMovieJson()).andExpect(status().isConflict());
    }

    private ResultActions putMovie(long id, String json) throws Exception {
        return mockMvc.perform(
                put("/movies/{id}", id).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions postMovie(String json) throws Exception {
        return mockMvc.perform(
                post("/movies").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String validMovieJson() {
        return """
        {
          "title": "Dune: Part Two",
          "synopsis": "Paul Atreides unites with the Fremen.",
          "genre": "Science fiction",
          "durationMinutes": 166,
          "ageRating": "12",
          "posterUrl": "https://example.com/dune2.jpg"
        }
        """;
    }
}
