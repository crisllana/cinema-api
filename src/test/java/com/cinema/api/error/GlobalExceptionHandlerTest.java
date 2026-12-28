package com.cinema.api.error;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cinema.api.FixedClockConfiguration;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(GlobalExceptionHandlerTest.TestController.class)
@Import({GlobalExceptionHandlerTest.TestController.class, FixedClockConfiguration.class})
class GlobalExceptionHandlerTest {

    @Autowired private MockMvc mockMvc;

    @Test
    void handleNotFound_domainResourceMissing_returns404() throws Exception {
        mockMvc.perform(get("/test/items/1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Item 1 not found"))
                .andExpect(jsonPath("$.path").value("/test/items/1"))
                .andExpect(jsonPath("$.timestamp").value("2026-12-18T18:00:00"));
    }

    @Test
    void handleConflict_conflictingRequest_returns409() throws Exception {
        mockMvc.perform(post("/test/items/1/duplicate"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Item 1 already exists"))
                .andExpect(jsonPath("$.path").value("/test/items/1/duplicate"));
    }

    @Test
    void handleOptimisticLock_concurrentModification_returns409() throws Exception {
        mockMvc.perform(put("/test/items/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(
                        jsonPath("$.message")
                                .value(
                                        "The resource was modified by another request; reload"
                                                + " it and try again"))
                .andExpect(jsonPath("$.path").value("/test/items/1"));
    }

    @Test
    void handleBusinessRule_ruleViolated_returns422() throws Exception {
        mockMvc.perform(post("/test/items/1/expire"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.error").value("Unprocessable Content"))
                .andExpect(jsonPath("$.message").value("Item 1 has expired"))
                .andExpect(jsonPath("$.path").value("/test/items/1/expire"))
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    void handleNoResource_unknownUrl_returns404() throws Exception {
        mockMvc.perform(get("/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Resource not found"))
                .andExpect(jsonPath("$.path").value("/does-not-exist"));
    }

    @Test
    void handleValidation_invalidBody_returns400WithFieldDetails() throws Exception {
        mockMvc.perform(
                        post("/test/items")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"name\": \"\", \"quantity\": -1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid input data"))
                .andExpect(jsonPath("$.details.name").value("Name is required"))
                .andExpect(jsonPath("$.details.quantity").value("Quantity must be positive"));
    }

    @Test
    void handleNotReadable_malformedJson_returns400() throws Exception {
        mockMvc.perform(
                        post("/test/items")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The request body is not valid JSON"))
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    void handleTypeMismatch_nonNumericId_returns400() throws Exception {
        mockMvc.perform(get("/test/items/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Parameter 'id' has an invalid value: abc"));
    }

    @Test
    void handleMethodNotSupported_wrongHttpMethod_returns405() throws Exception {
        mockMvc.perform(delete("/test/items"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.error").value("Method Not Allowed"))
                .andExpect(
                        jsonPath("$.message")
                                .value("Method DELETE is not supported for this endpoint"));
    }

    @Test
    void handleGeneric_unexpectedException_returns500WithoutInternalDetails() throws Exception {
        mockMvc.perform(get("/test/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("An internal error occurred"));
    }

    @Test
    void handleGeneric_unsupportedMediaType_keepsSpringStatus() throws Exception {
        mockMvc.perform(post("/test/items").contentType(MediaType.TEXT_PLAIN).content("hello"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));
    }

    record ItemRequest(
            @NotBlank(message = "Name is required") String name,
            @Positive(message = "Quantity must be positive") int quantity) {}

    static class ItemNotFoundException extends NotFoundException {
        private static final long serialVersionUID = 1L;

        ItemNotFoundException(long id) {
            super("Item " + id + " not found");
        }
    }

    static class ItemAlreadyExistsException extends ConflictException {
        private static final long serialVersionUID = 1L;

        ItemAlreadyExistsException(long id) {
            super("Item " + id + " already exists");
        }
    }

    static class ItemExpiredException extends BusinessRuleException {
        private static final long serialVersionUID = 1L;

        ItemExpiredException(long id) {
            super("Item " + id + " has expired");
        }
    }

    // Test-only controller that triggers each kind of error
    @RestController
    static class TestController {

        @GetMapping("/test/items/{id}")
        String getItem(@PathVariable long id) {
            throw new ItemNotFoundException(id);
        }

        @PutMapping("/test/items/{id}")
        String updateItem(@PathVariable long id) {
            throw new OptimisticLockingFailureException("Row was updated by another transaction");
        }

        @PostMapping("/test/items/{id}/duplicate")
        String duplicateItem(@PathVariable long id) {
            throw new ItemAlreadyExistsException(id);
        }

        @PostMapping("/test/items/{id}/expire")
        String expireItem(@PathVariable long id) {
            throw new ItemExpiredException(id);
        }

        @PostMapping("/test/items")
        String createItem(@Valid @RequestBody ItemRequest request) {
            return request.name();
        }

        @GetMapping("/test/boom")
        String boom() {
            throw new IllegalStateException("database password is secret123");
        }
    }
}
