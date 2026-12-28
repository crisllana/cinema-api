package com.cinema.api.movie;

import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MovieService {

    // Name of the unique constraint on movies.title in V1__create_movies.sql
    static final String TITLE_CONSTRAINT = "uk_movies_title";

    private final MovieRepository movies;

    public MovieService(MovieRepository movies) {
        this.movies = movies;
    }

    @Transactional
    public MovieResponse create(MovieRequest request) {
        if (movies.existsByTitle(request.title())) {
            throw new MovieTitleAlreadyExistsException(request.title());
        }
        return MovieResponse.from(saveUniqueTitle(request.toMovie()));
    }

    @Transactional
    public MovieResponse update(long id, MovieRequest request) {
        Movie movie = findActiveMovie(id);
        if (movies.existsByTitleAndIdNot(request.title(), id)) {
            throw new MovieTitleAlreadyExistsException(request.title());
        }
        request.applyTo(movie);
        return MovieResponse.from(saveUniqueTitle(movie));
    }

    // Saves now, so that a title taken by another request between the check and the write
    // (uk_movies_title) becomes a 409 here instead of a 500 at commit
    private Movie saveUniqueTitle(Movie movie) {
        try {
            return movies.saveAndFlush(movie);
        } catch (DataIntegrityViolationException ex) {
            if (violates(ex, TITLE_CONSTRAINT)) {
                throw new MovieTitleAlreadyExistsException(movie.getTitle());
            }
            throw ex;
        }
    }

    private static boolean violates(DataIntegrityViolationException ex, String constraint) {
        String message = ex.getMostSpecificCause().getMessage();
        return message != null && message.contains(constraint);
    }

    @Transactional(readOnly = true)
    public MovieResponse findById(long id) {
        return MovieResponse.from(findActiveMovie(id));
    }

    // Soft delete: the row stays, with active = false. Flushed here so that a concurrent change
    // (stale version) fails inside this call rather than at commit.
    @Transactional
    public void withdraw(long id) {
        Movie movie = findActiveMovie(id);
        movie.withdraw();
        movies.saveAndFlush(movie);
    }

    private Movie findActiveMovie(long id) {
        return movies.findByIdAndActiveTrue(id).orElseThrow(() -> new MovieNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<MovieResponse> findActive() {
        return movies.findByActiveTrueOrderByTitleAsc().stream().map(MovieResponse::from).toList();
    }
}
