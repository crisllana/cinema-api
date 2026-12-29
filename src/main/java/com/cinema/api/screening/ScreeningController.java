package com.cinema.api.screening;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/screenings")
public class ScreeningController {

    private final ScreeningService screeningService;

    public ScreeningController(ScreeningService screeningService) {
        this.screeningService = screeningService;
    }

    @Operation(
            summary =
                    "Schedule a movie in a room; the end time includes the movie duration and the"
                            + " cleaning time")
    @PostMapping
    public ResponseEntity<ScreeningResponse> schedule(
            @Valid @RequestBody ScreeningRequest request) {
        ScreeningResponse created = screeningService.schedule(request);
        URI location =
                ServletUriComponentsBuilder.fromCurrentRequest()
                        .path("/{id}")
                        .buildAndExpand(created.id())
                        .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Get a screening with its movie, room, times and price")
    @GetMapping("/{id}")
    public ScreeningResponse findById(@PathVariable long id) {
        return screeningService.findById(id);
    }
}
