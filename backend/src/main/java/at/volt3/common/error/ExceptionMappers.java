package at.volt3.common.error;

import io.quarkus.security.AuthenticationFailedException;
import io.quarkus.security.ForbiddenException;
import io.quarkus.security.UnauthorizedException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.Comparator;
import java.util.List;
import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

/** Maps every exception to {@link ApiError} so clients only ever see one error shape. */
public class ExceptionMappers {

    private static final Logger LOG = Logger.getLogger(ExceptionMappers.class);

    @ServerExceptionMapper
    public Response api(ApiException e) {
        return respond(new ApiError(e.status(), e.code(), e.getMessage(), e.fields()));
    }

    @ServerExceptionMapper
    public Response validation(ConstraintViolationException e) {
        List<ApiError.FieldError> fields = e.getConstraintViolations().stream()
                .map(v -> new ApiError.FieldError(fieldName(v), codeOf(v), v.getMessage()))
                .sorted(Comparator.comparing(ApiError.FieldError::field))
                .toList();
        return respond(new ApiError(400, "VALIDATION_FAILED", "Some fields are invalid.", fields));
    }

    @ServerExceptionMapper({UnauthorizedException.class, AuthenticationFailedException.class})
    public Response unauthorized(RuntimeException e) {
        return respond(new ApiError(401, "UNAUTHORIZED", "Log in to continue."));
    }

    @ServerExceptionMapper
    public Response forbidden(ForbiddenException e) {
        return respond(new ApiError(403, "FORBIDDEN", "You are not allowed to do this."));
    }

    @ServerExceptionMapper
    public Response web(WebApplicationException e) {
        int status = e.getResponse().getStatus();
        String code = switch (status) {
            case 400 -> "BAD_REQUEST";
            case 404 -> "NOT_FOUND";
            case 405 -> "METHOD_NOT_ALLOWED";
            case 406, 415 -> "UNSUPPORTED_MEDIA_TYPE";
            default -> "HTTP_" + status;
        };
        String message = status == 400 ? "The request could not be read." : "Request failed.";
        if (status == 404) {
            message = "This resource does not exist.";
        }
        return respond(new ApiError(status, code, message));
    }

    @ServerExceptionMapper
    public Response unexpected(Exception e) {
        LOG.error("Unhandled exception", e);
        return respond(new ApiError(500, "INTERNAL_ERROR", "Something went wrong on our side."));
    }

    private static Response respond(ApiError error) {
        return Response.status(error.status()).type(MediaType.APPLICATION_JSON).entity(error).build();
    }

    /** "register.request.email" becomes "email", nested properties keep their path ("filters.minPowerKw"). */
    private static String fieldName(ConstraintViolation<?> v) {
        StringBuilder name = new StringBuilder();
        int index = 0;
        for (Path.Node node : v.getPropertyPath()) {
            if (index++ < 2 || node.getName() == null) {
                continue; // method name and parameter name
            }
            if (!name.isEmpty()) {
                name.append('.');
            }
            name.append(node.getName());
        }
        return name.isEmpty() ? "request" : name.toString();
    }

    private static String codeOf(ConstraintViolation<?> v) {
        String annotation = v.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName();
        return switch (annotation) {
            case "NotBlank", "NotNull", "NotEmpty" -> "REQUIRED";
            case "Email" -> "INVALID_EMAIL";
            case "Size" -> "INVALID_LENGTH";
            case "Min", "DecimalMin", "Positive", "PositiveOrZero" -> "TOO_SMALL";
            case "Max", "DecimalMax" -> "TOO_LARGE";
            default -> "INVALID";
        };
    }
}
