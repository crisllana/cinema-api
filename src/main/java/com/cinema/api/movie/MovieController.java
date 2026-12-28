package com.cinema.api.movie;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/movies")
public class MovieController {

    private final MovieService movieService;

    public MovieController(MovieService movieService) {
        this.movieService = movieService;
    }

    @Operation(summary = "Add a movie to the catalogue")
    @PostMapping
    public ResponseEntity<MovieResponse> create(@Valid @RequestBody MovieRequest request) {
        MovieResponse created = movieService.create(request);
        URI location =
                ServletUriComponentsBuilder.fromCurrentRequest()
                        .path("/{id}")
                        .buildAndExpand(created.id())
                        .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Get an active movie")
    @GetMapping("/{id}")
    public MovieResponse findById(@PathVariable long id) {
        return movieService.findById(id);
    }

    @Operation(summary = "Withdraw a movie (soft delete: it is kept but no longer listed)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void withdraw(@PathVariable long id) {
        movieService.withdraw(id);
    }

    @Operation(summary = "Edit a movie")
    @PutMapping("/{id}")
    public MovieResponse update(@PathVariable long id, @Valid @RequestBody MovieRequest request) {
        return movieService.update(id, request);
    }

    @Operation(summary = "List the active movies, sorted by title")
    @GetMapping
    public List<MovieResponse> findActive() {
        return movieService.findActive();
    }
}
