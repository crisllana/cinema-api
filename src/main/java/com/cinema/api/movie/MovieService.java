package com.cinema.api.movie;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MovieService {

    private final MovieRepository movies;

    public MovieService(MovieRepository movies) {
        this.movies = movies;
    }

    @Transactional
    public MovieResponse create(MovieRequest request) {
        return MovieResponse.from(movies.save(request.toMovie()));
    }

    @Transactional(readOnly = true)
    public List<MovieResponse> findActive() {
        return movies.findByActiveTrueOrderByTitleAsc().stream().map(MovieResponse::from).toList();
    }
}
