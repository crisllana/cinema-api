package com.cinema.api.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ApiErrorTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 18, 18, 0);

    @Test
    void details_mapModifiedAfterCreation_keepsUnmodifiableCopyInOrder() {
        Map<String, String> original = new LinkedHashMap<>();
        original.put("title", "Title is required");
        original.put("durationMinutes", "Duration must be positive");

        ApiError error =
                new ApiError(NOW, 400, "Bad Request", "Invalid input data", "/movies", original);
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
        ApiError error =
                new ApiError(NOW, 404, "Not Found", "Resource not found", "/movies/1", null);

        assertThat(error.details()).isNull();
    }
}
