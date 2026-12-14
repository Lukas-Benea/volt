package at.volt3.common.error;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/**
 * The one error format of the API. {@code code} is a stable key the frontend translates;
 * {@code message} is an English fallback.
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiError(int status, String code, String message, List<FieldError> fields) {

    public ApiError(int status, String code, String message) {
        this(status, code, message, List.of());
    }

    public record FieldError(String field, String code, String message) {}
}
