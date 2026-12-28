package com.cinema.api.movie;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
}
