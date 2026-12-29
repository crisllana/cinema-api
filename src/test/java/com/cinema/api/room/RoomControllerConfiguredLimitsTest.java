package com.cinema.api.room;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cinema.api.FixedClockConfiguration;
import com.cinema.api.config.CinemaProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// The maximum room size comes from configuration, not from constants in the code
@WebMvcTest(
        controllers = RoomController.class,
        properties = {"cinema.max-seat-rows=5", "cinema.max-seats-per-row=6"})
@Import(FixedClockConfiguration.class)
@EnableConfigurationProperties(CinemaProperties.class)
class RoomControllerConfiguredLimitsTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private RoomService roomService;

    @Test
    void create_aboveConfiguredMaximum_returns400WithConfiguredLimits() throws Exception {
        mockMvc.perform(
                        post("/rooms")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"name\": \"Room 1\", \"seatRows\": 6, \"seatsPerRow\":"
                                                + " 7}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.seatRows").value("Rows must be at most 5"))
                .andExpect(
                        jsonPath("$.details.seatsPerRow").value("Seats per row must be at most 6"));
    }

    @Test
    void create_atConfiguredMaximum_returns201() throws Exception {
        when(roomService.create(any(RoomRequest.class)))
                .thenReturn(new RoomResponse(1L, "Room 1", 5, 6));

        mockMvc.perform(
                        post("/rooms")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"name\": \"Room 1\", \"seatRows\": 5, \"seatsPerRow\":"
                                                + " 6}"))
                .andExpect(status().isCreated());
    }
}
