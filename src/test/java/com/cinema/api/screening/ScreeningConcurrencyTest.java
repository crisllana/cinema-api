package com.cinema.api.screening;

import static org.assertj.core.api.Assertions.assertThat;

import com.cinema.api.TestcontainersConfiguration;
import com.cinema.api.movie.Movie;
import com.cinema.api.movie.MovieRepository;
import com.cinema.api.room.Room;
import com.cinema.api.room.RoomRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

// [it] Two requests schedule the same slot in the same room at the same moment. The room lock
// makes them run one after the other, so exactly one succeeds and the other sees the overlap.
// Not @Transactional: each request must commit on its own connection.
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ScreeningConcurrencyTest {

    @Autowired private ScreeningService screeningService;
    @Autowired private ScreeningRepository screenings;
    @Autowired private MovieRepository movies;
    @Autowired private RoomRepository rooms;

    @AfterEach
    void cleanUp() {
        screenings.deleteAll();
        rooms.deleteAll();
        movies.deleteAll();
    }

    // Repeated because a race may not happen on every run
    @RepeatedTest(5)
    void schedule_sameSlotTwiceAtOnce_exactlyOneSucceeds() throws Exception {
        Movie movie = movies.save(new Movie("Dune", null, "Science fiction", 105, "12", null));
        Room room = rooms.save(new Room("Room 1", 10, 12));
        var request =
                new ScreeningRequest(
                        movie.getId(),
                        room.getId(),
                        LocalDateTime.of(2027, 1, 15, 20, 0),
                        new BigDecimal("8.50"));

        List<Object> outcomes = runAtTheSameTime(() -> screeningService.schedule(request), 2);

        assertThat(outcomes).filteredOn(ScreeningResponse.class::isInstance).hasSize(1);
        assertThat(outcomes).filteredOn(ScreeningOverlapsException.class::isInstance).hasSize(1);
        assertThat(screenings.count()).isEqualTo(1);
    }

    // Starts the calls together and returns each one's result or thrown exception
    private static List<Object> runAtTheSameTime(Callable<?> call, int times) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(times);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < times; i++) {
                futures.add(
                        executor.submit(
                                () -> {
                                    start.await();
                                    return call.call();
                                }));
            }
            start.countDown();
            List<Object> outcomes = new ArrayList<>();
            for (Future<?> future : futures) {
                try {
                    outcomes.add(future.get(30, TimeUnit.SECONDS));
                } catch (ExecutionException ex) {
                    outcomes.add(ex.getCause());
                }
            }
            return outcomes;
        } finally {
            executor.shutdownNow();
        }
    }
}
