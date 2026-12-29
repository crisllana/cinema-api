package com.cinema.api.screening;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cinema.api.FixedClockConfiguration;
import com.cinema.api.movie.MovieNotFoundException;
import com.cinema.api.room.RoomNotFoundException;
import com.cinema.api.screening.ScreeningResponse.MovieSummary;
import com.cinema.api.screening.ScreeningResponse.RoomSummary;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(ScreeningController.class)
@Import(FixedClockConfiguration.class)
class ScreeningControllerTest {

    private static final String VALID_REQUEST =
            """
            {"movieId": 7, "roomId": 1, "startTime": "2026-12-20T20:30:00", "price": 8.50}
            """;

    private static final ScreeningResponse SCREENING =
            new ScreeningResponse(
                    42L,
                    new MovieSummary(7L, "Dune: Part Two", 166),
                    new RoomSummary(1L, "Room 1"),
                    LocalDateTime.of(2026, 12, 20, 20, 30),
                    LocalDateTime.of(2026, 12, 20, 23, 31),
                    new BigDecimal("8.50"));

    @Autowired private MockMvc mockMvc;
    @MockitoBean private ScreeningService screeningService;

    @Test
    void schedule_validScreening_returns201WithEndTimeIncludingCleaning() throws Exception {
        when(screeningService.schedule(any(ScreeningRequest.class))).thenReturn(SCREENING);

        postScreening(VALID_REQUEST)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/screenings/42"))
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.movie.id").value(7))
                .andExpect(jsonPath("$.movie.title").value("Dune: Part Two"))
                .andExpect(jsonPath("$.movie.durationMinutes").value(166))
                .andExpect(jsonPath("$.room.id").value(1))
                .andExpect(jsonPath("$.room.name").value("Room 1"))
                .andExpect(jsonPath("$.startTime").value("2026-12-20T20:30:00"))
                .andExpect(jsonPath("$.endTime").value("2026-12-20T23:31:00"))
                .andExpect(jsonPath("$.price").value(8.50));
    }

    @Test
    void schedule_overlappingScreening_returns409WithMessage() throws Exception {
        when(screeningService.schedule(any(ScreeningRequest.class)))
                .thenThrow(
                        new ScreeningOverlapsException(
                                "Room 1",
                                LocalDateTime.of(2026, 12, 20, 20, 30),
                                LocalDateTime.of(2026, 12, 20, 23, 31)));

        postScreening(VALID_REQUEST)
                .andExpect(status().isConflict())
                .andExpect(
                        jsonPath("$.message")
                                .value(
                                        "Room \"Room 1\" already has a screening between"
                                                + " 2026-12-20T20:30 and 2026-12-20T23:31"));
    }

    @Test
    void schedule_unknownMovie_returns404() throws Exception {
        when(screeningService.schedule(any(ScreeningRequest.class)))
                .thenThrow(new MovieNotFoundException(7));

        postScreening(VALID_REQUEST)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Movie 7 not found"));
    }

    @Test
    void schedule_unknownRoom_returns404() throws Exception {
        when(screeningService.schedule(any(ScreeningRequest.class)))
                .thenThrow(new RoomNotFoundException(1));

        postScreening(VALID_REQUEST)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Room 1 not found"));
    }

    @Test
    void schedule_missingMovieRoomAndStart_returns400WithFieldErrors() throws Exception {
        postScreening("{\"price\": 8.50}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.movieId").value("Movie is required"))
                .andExpect(jsonPath("$.details.roomId").value("Room is required"))
                .andExpect(jsonPath("$.details.startTime").value("Start time is required"));
        verifyNoInteractions(screeningService);
    }

    @Test
    void schedule_startTimeNotADate_returns400() throws Exception {
        postScreening(VALID_REQUEST.replace("2026-12-20T20:30:00", "tonight"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(screeningService);
    }

    @Test
    void schedule_missingPrice_returns400WithPriceError() throws Exception {
        postScreening(VALID_REQUEST.replace(", \"price\": 8.50", ""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.price").value("Price is required"));
        verifyNoInteractions(screeningService);
    }

    @Test
    void schedule_zeroPrice_returns400WithPriceError() throws Exception {
        postScreening(VALID_REQUEST.replace("8.50", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.price").value("Price must be positive"));
        verifyNoInteractions(screeningService);
    }

    @Test
    void schedule_negativePrice_returns400WithPriceError() throws Exception {
        postScreening(VALID_REQUEST.replace("8.50", "-3"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.price").value("Price must be positive"));
        verifyNoInteractions(screeningService);
    }

    @Test
    void schedule_priceWithThreeDecimals_returns400WithPriceError() throws Exception {
        postScreening(VALID_REQUEST.replace("8.50", "8.555"))
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.details.price")
                                .value("Price must have at most 8 digits and 2 decimals"));
        verifyNoInteractions(screeningService);
    }

    @Test
    void schedule_startInThePast_returns422() throws Exception {
        when(screeningService.schedule(any(ScreeningRequest.class)))
                .thenThrow(new ScreeningInThePastException(LocalDateTime.of(2026, 12, 18, 17, 59)));

        postScreening(VALID_REQUEST)
                .andExpect(status().isUnprocessableContent())
                .andExpect(
                        jsonPath("$.message")
                                .value("A screening cannot start in the past (2026-12-18T17:59)"));
    }

    @Test
    void schedule_withdrawnMovie_returns422() throws Exception {
        when(screeningService.schedule(any(ScreeningRequest.class)))
                .thenThrow(new MovieNotSchedulableException(7));

        postScreening(VALID_REQUEST)
                .andExpect(status().isUnprocessableContent())
                .andExpect(
                        jsonPath("$.message")
                                .value("Movie 7 has been withdrawn and cannot be scheduled"));
    }

    @Test
    void findById_existingScreening_returns200WithMovieRoomTimesAndPrice() throws Exception {
        when(screeningService.findById(42L)).thenReturn(SCREENING);

        mockMvc.perform(get("/screenings/42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.movie.title").value("Dune: Part Two"))
                .andExpect(jsonPath("$.room.name").value("Room 1"))
                .andExpect(jsonPath("$.startTime").value("2026-12-20T20:30:00"))
                .andExpect(jsonPath("$.endTime").value("2026-12-20T23:31:00"))
                .andExpect(jsonPath("$.price").value(8.50));
    }

    @Test
    void findById_unknownScreening_returns404() throws Exception {
        when(screeningService.findById(99L)).thenThrow(new ScreeningNotFoundException(99));

        mockMvc.perform(get("/screenings/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Screening 99 not found"));
    }

    private ResultActions postScreening(String json) throws Exception {
        return mockMvc.perform(
                post("/screenings").contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
