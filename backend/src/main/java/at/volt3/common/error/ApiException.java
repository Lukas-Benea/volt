package at.volt3.common.error;

import java.util.List;

/**
 * Expected business error with a stable code. The exception mapper turns it into {@link ApiError}.
 */
public class ApiException extends RuntimeException {

    private final int status;
    private final String code;
    private final List<ApiError.FieldError> fields;

    public ApiException(int status, String code, String message) {
        this(status, code, message, List.of());
    }

    public ApiException(int status, String code, String message, List<ApiError.FieldError> fields) {
        super(message);
        this.status = status;
        this.code = code;
        this.fields = fields;
    }

    public static ApiException notFound(String what) {
        return new ApiException(404, "NOT_FOUND", what + " was not found.");
    }

    public static ApiException field(int status, String code, String field, String message) {
        return new ApiException(status, code, message, List.of(new ApiError.FieldError(field, code, message)));
    }

    public int status() {
        return status;
    }

    public String code() {
        return code;
    }

    public List<ApiError.FieldError> fields() {
        return fields;
    }
}
