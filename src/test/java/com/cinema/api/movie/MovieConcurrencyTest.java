package com.cinema.api.movie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cinema.api.TestcontainersConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

// [it] Two real transactions on separate connections, interleaved in a fixed order: transaction
// A reads the movie, transaction B changes it and commits, then A writes its stale copy.
// Not @Transactional: each transaction must commit for the other one to see it.
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class MovieConcurrencyTest {

    @Autowired private MovieRepository movies;
    @Autowired private MovieService movieService;
    @Autowired private PlatformTransactionManager transactionManager;

    private TransactionTemplate transactionA;
    private TransactionTemplate transactionB;
    private Long id;

    @BeforeEach
    void setUp() {
        transactionA = new TransactionTemplate(transactionManager);
        transactionB = new TransactionTemplate(transactionManager);
        // Suspends A and runs on its own connection, committing before A continues
        transactionB.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        id = movies.save(new Movie("Dune", "Synopsis", "Drama", 155, "12", null)).getId();
    }

    @AfterEach
    void cleanUp() {
        movies.deleteAll();
    }

    @Test
    void withdraw_movieWithdrawnByAnotherRequestMeanwhile_failsWithOptimisticLock() {
        assertThatThrownBy(
                        () ->
                                transactionA.executeWithoutResult(
                                        status -> {
                                            Movie stale =
                                                    movies.findByIdAndActiveTrue(id).orElseThrow();
                                            transactionB.executeWithoutResult(
                                                    s -> movieService.withdraw(id));

                                            stale.withdraw();
                                            movies.saveAndFlush(stale);
                                        }))
                .isInstanceOf(OptimisticLockingFailureException.class);

        Movie stored = movies.findById(id).orElseThrow();
        assertThat(stored.isActive()).isFalse();
    }

    @Test
    void update_movieWithdrawnByAnotherRequestMeanwhile_failsAndKeepsItWithdrawn() {
        assertThatThrownBy(
                        () ->
                                transactionA.executeWithoutResult(
                                        status -> {
                                            Movie stale =
                                                    movies.findByIdAndActiveTrue(id).orElseThrow();
                                            transactionB.executeWithoutResult(
                                                    s -> movieService.withdraw(id));

                                            stale.update(
                                                    "Dune: Part One",
                                                    "Synopsis",
                                                    "Drama",
                                                    155,
                                                    "12",
                                                    null);
                                            movies.saveAndFlush(stale);
                                        }))
                .isInstanceOf(OptimisticLockingFailureException.class);

        Movie stored = movies.findById(id).orElseThrow();
        assertThat(stored.isActive()).isFalse();
        assertThat(stored.getTitle()).isEqualTo("Dune");
    }
}
