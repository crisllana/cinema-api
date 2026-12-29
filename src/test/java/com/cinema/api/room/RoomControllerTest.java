package com.cinema.api.room;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cinema.api.FixedClockConfiguration;
import com.cinema.api.config.CinemaProperties;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

// Default limits: at most 30 rows and 40 seats per row
@WebMvcTest(RoomController.class)
@Import(FixedClockConfiguration.class)
@EnableConfigurationProperties(CinemaProperties.class)
class RoomControllerTest {

    private static final RoomResponse ROOM_1 = new RoomResponse(3L, "Room 1", 10, 12);

    @Autowired private MockMvc mockMvc;
    @MockitoBean private RoomService roomService;

    @Test
    void create_validRoom_returns201WithLocationAndBody() throws Exception {
        when(roomService.create(any(RoomRequest.class))).thenReturn(ROOM_1);

        postRoom("{\"name\": \"Room 1\", \"seatRows\": 10, \"seatsPerRow\": 12}")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/rooms/3"))
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.name").value("Room 1"))
                .andExpect(jsonPath("$.seatRows").value(10))
                .andExpect(jsonPath("$.seatsPerRow").value(12));
    }

    @Test
    void create_largestAllowedRoom_returns201() throws Exception {
        when(roomService.create(any(RoomRequest.class))).thenReturn(ROOM_1);

        postRoom("{\"name\": \"IMAX\", \"seatRows\": 30, \"seatsPerRow\": 40}")
                .andExpect(status().isCreated());
    }

    @Test
    void findAll_roomsExist_returns200WithList() throws Exception {
        when(roomService.findAll()).thenReturn(List.of(ROOM_1));

        mockMvc.perform(get("/rooms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Room 1"));
    }

    @Test
    void findAll_noRooms_returns200WithEmptyArray() throws Exception {
        when(roomService.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/rooms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void create_zeroRows_returns400WithRowsError() throws Exception {
        postRoom("{\"name\": \"Room 1\", \"seatRows\": 0, \"seatsPerRow\": 12}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid input data"))
                .andExpect(jsonPath("$.details.seatRows").value("Rows must be positive"));
        verifyNoInteractions(roomService);
    }

    @Test
    void create_negativeSeatsPerRow_returns400WithSeatsError() throws Exception {
        postRoom("{\"name\": \"Room 1\", \"seatRows\": 10, \"seatsPerRow\": -1}")
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.details.seatsPerRow").value("Seats per row must be positive"));
        verifyNoInteractions(roomService);
    }

    @Test
    void create_aboveConfiguredMaximum_returns400WithBothFieldErrors() throws Exception {
        postRoom("{\"name\": \"Room 1\", \"seatRows\": 31, \"seatsPerRow\": 41}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.seatRows").value("Rows must be at most 30"))
                .andExpect(
                        jsonPath("$.details.seatsPerRow")
                                .value("Seats per row must be at most 40"));
        verifyNoInteractions(roomService);
    }

    @Test
    void create_emptyBody_returns400WithEveryRequiredField() throws Exception {
        postRoom("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.name").value("Name is required"))
                .andExpect(jsonPath("$.details.seatRows").value("Rows are required"))
                .andExpect(jsonPath("$.details.seatsPerRow").value("Seats per row are required"));
        verifyNoInteractions(roomService);
    }

    @Test
    void create_nameTooLong_returns400WithNameError() throws Exception {
        postRoom("{\"name\": \"" + "x".repeat(51) + "\", \"seatRows\": 10, \"seatsPerRow\": 12}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.name").value("Name must be at most 50 characters"));
        verifyNoInteractions(roomService);
    }

    @Test
    void create_duplicateName_returns409WithMessage() throws Exception {
        when(roomService.create(any(RoomRequest.class)))
                .thenThrow(new RoomNameAlreadyExistsException("Room 1"));

        postRoom("{\"name\": \"Room 1\", \"seatRows\": 10, \"seatsPerRow\": 12}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("A room named \"Room 1\" already exists"));
    }

    private ResultActions postRoom(String json) throws Exception {
        return mockMvc.perform(
                post("/rooms").contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
