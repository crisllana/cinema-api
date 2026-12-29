package com.cinema.api.room;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cinema.api.TestcontainersConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

// [it] The whole application against MySQL: proves the size validator gets the configured
// limits outside the @WebMvcTest slice, and that a created room is listed.
// Same configuration as ApiDocsAndHealthTest, so the Spring context (and container) is shared.
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RoomApiTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private RoomRepository rooms;

    @AfterEach
    void cleanUp() {
        rooms.deleteAll();
    }

    @Test
    void createRoom_validRoom_isListedInGetRooms() throws Exception {
        mockMvc.perform(
                        post("/rooms")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"name\": \"Room 1\", \"seatRows\": 10, \"seatsPerRow\":"
                                                + " 12}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber());

        mockMvc.perform(get("/rooms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Room 1"))
                .andExpect(jsonPath("$[0].seatRows").value(10))
                .andExpect(jsonPath("$[0].seatsPerRow").value(12));
    }

    @Test
    void createRoom_aboveConfiguredMaximum_returns400WithFieldErrors() throws Exception {
        mockMvc.perform(
                        post("/rooms")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"name\": \"Room 1\", \"seatRows\": 31, \"seatsPerRow\":"
                                                + " 41}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.seatRows").value("Rows must be at most 30"))
                .andExpect(
                        jsonPath("$.details.seatsPerRow")
                                .value("Seats per row must be at most 40"));
    }
}
