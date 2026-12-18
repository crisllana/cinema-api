package com.cinema.api.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ApiErrorTest {

    @Test
    void details_mapModifiedAfterCreation_keepsUnmodifiableCopyInOrder() {
        Map<String, String> original = new LinkedHashMap<>();
        original.put("title", "Title is required");
        original.put("durationMinutes", "Duration must be positive");

        ApiError error =
                new ApiError(400, "Bad Request", "Invalid input data", "/movies", original);
        original.put("genre", "Genre is required");

        assertThat(error.details())
                .containsExactly(
                        Map.entry("title", "Title is required"),
                        Map.entry("durationMinutes", "Duration must be positive"));
        assertThatThrownBy(() -> error.details().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void details_null_staysNull() {
        ApiError error = new ApiError(404, "Not Found", "Resource not found", "/movies/1");

        assertThat(error.details()).isNull();
    }

    @Test
    void constructor_withoutTimestamp_setsCurrentTimestamp() {
        ApiError error = new ApiError(404, "Not Found", "Resource not found", "/movies/1");

        assertThat(error.timestamp()).isNotNull();
    }
}
