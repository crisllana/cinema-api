package com.cinema.api.error;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLIntegrityConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

class UniqueConstraintsTest {

    @Test
    void isViolated_messageNamesTheConstraint_returnsTrue() {
        assertThat(
                        UniqueConstraints.isViolated(
                                violation("Duplicate entry 'Room 1' for key 'rooms.uk_rooms_name'"),
                                "uk_rooms_name"))
                .isTrue();
    }

    @Test
    void isViolated_otherConstraintOrError_returnsFalse() {
        assertThat(
                        UniqueConstraints.isViolated(
                                violation("Duplicate entry 'x' for key 'movies.uk_movies_title'"),
                                "uk_rooms_name"))
                .isFalse();
        assertThat(
                        UniqueConstraints.isViolated(
                                violation("Column 'name' cannot be null"), "uk_rooms_name"))
                .isFalse();
    }

    @Test
    void isViolated_causeWithoutMessage_returnsFalse() {
        assertThat(UniqueConstraints.isViolated(violation(null), "uk_rooms_name")).isFalse();
    }

    private static DataIntegrityViolationException violation(String databaseMessage) {
        return new DataIntegrityViolationException(
                "could not execute statement",
                new SQLIntegrityConstraintViolationException(databaseMessage));
    }
}
