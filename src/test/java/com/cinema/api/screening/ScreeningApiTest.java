package com.cinema.api.screening;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cinema.api.TestcontainersConfiguration;
import com.cinema.api.movie.Movie;
import com.cinema.api.movie.MovieRepository;
import com.cinema.api.room.Room;
import com.cinema.api.room.RoomRepository;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

// [it] The whole application against MySQL: GET /screenings/{id} reads the lazy movie and room
// inside the service transaction (open-in-view is off). Same configuration as RoomApiTest, so
// the Spring context is shared.
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ScreeningApiTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ScreeningRepository screenings;
    @Autowired private MovieRepository movies;
    @Autowired private RoomRepository rooms;

    @AfterEach
    void cleanUp() {
        screenings.deleteAll();
        rooms.deleteAll();
        movies.deleteAll();
    }

    @Test
    void scheduleThenGet_validScreening_returnsTheStoredScreening() throws Exception {
        Movie movie =
                movies.save(new Movie("Dune: Part Two", null, "Science fiction", 166, "12", null));
        Room room = rooms.save(new Room("Room 1", 10, 12));
        // The full app uses the real clock, so the start must always be in the future
        LocalDateTime start = LocalDate.now(ZoneId.of("Europe/Madrid")).plusDays(30).atTime(20, 30);

        String created =
                mockMvc.perform(
                                post("/screenings")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                """
                                                {"movieId": %d, "roomId": %d,
                                                 "startTime": "%s", "price": 8.50}
                                                """
                                                        .formatted(
                                                                movie.getId(),
                                                                room.getId(),
                                                                start)))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        Number id = JsonPath.read(created, "$.id");

        mockMvc.perform(get("/screenings/{id}", id.longValue()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movie.title").value("Dune: Part Two"))
                .andExpect(jsonPath("$.movie.durationMinutes").value(166))
                .andExpect(jsonPath("$.room.name").value("Room 1"))
                .andExpect(jsonPath("$.startTime").value(start + ":00"))
                .andExpect(jsonPath("$.endTime").value(start.plusMinutes(166 + 15) + ":00"))
                .andExpect(jsonPath("$.price").value(8.50));
    }
}
