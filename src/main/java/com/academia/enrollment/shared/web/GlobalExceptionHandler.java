package com.academia.enrollment.shared.web;

import com.academia.enrollment.shared.error.BusinessRuleViolationException;
import com.academia.enrollment.shared.error.ErrorCode;
import com.academia.enrollment.shared.error.InvalidCredentialsException;
import com.academia.enrollment.shared.error.InvalidRequestException;
import com.academia.enrollment.shared.error.ResourceNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.Nullable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.web.firewall.RequestRejectedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Traduce cualquier excepción a un {@link ApiError} uniforme:
 * <ul>
 *   <li>400 - entrada inválida (Bean Validation, JSON mal formado, parámetros con formato incorrecto,
 *       rango de fechas inválido)</li>
 *   <li>401 - sin token, token rechazado o credenciales incorrectas</li>
 *   <li>403 - token válido sin el permiso necesario</li>
 *   <li>404 - recurso inexistente</li>
 *   <li>409 - violación de regla de negocio o de una restricción de la base de datos</li>
 *   <li>otros errores del protocolo (405, 415, ...) y 500 con el mismo formato</li>
 * </ul>
 * Extiende {@link ResponseEntityExceptionHandler} para que también las excepciones internas
 * de Spring MVC usen este formato. Los filtros de seguridad, que actúan antes de Spring MVC, delegan
 * aquí sus errores 401 y 403.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final Clock clock;

    public GlobalExceptionHandler(Clock clock) {
        this.clock = clock;
    }

    // ---- Excepciones de los casos de uso -------------------------------------------------

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Object> handleResourceNotFound(ResourceNotFoundException ex, WebRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.errorCode(), ex.getMessage(), request, List.of(), new HttpHeaders());
    }

    @ExceptionHandler(BusinessRuleViolationException.class)
    public ResponseEntity<Object> handleBusinessRuleViolation(BusinessRuleViolationException ex, WebRequest request) {
        return build(HttpStatus.CONFLICT, ex.errorCode(), ex.getMessage(), request, List.of(), new HttpHeaders());
    }

    /**
     * Red de seguridad: una restricción de la base de datos que ningún caso de uso tradujo
     * (los casos de uso traducen las conocidas a su propio {@link ErrorCode}). La transacción
     * ya hizo rollback; no se exponen detalles internos del motor.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> handleDataIntegrityViolation(DataIntegrityViolationException ex, WebRequest request) {
        log.warn("Violación de restricción de base de datos no traducida", ex);
        return build(HttpStatus.CONFLICT, ErrorCode.DATA_INTEGRITY_VIOLATION,
                "La operación viola una restricción de integridad de los datos.",
                request, List.of(), new HttpHeaders());
    }

    // ---- Autenticación y autorización ------------------------------------------------------

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<Object> handleInvalidCredentials(InvalidCredentialsException ex, WebRequest request) {
        return unauthorized(ex.errorCode(), ex.getMessage(), request);
    }

    /** No se informa el motivo del rechazo del token (firma, expiración, emisor). */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Object> handleAuthentication(AuthenticationException ex, WebRequest request) {
        if (ex instanceof InvalidBearerTokenException) {
            return unauthorized(ErrorCode.TOKEN_INVALID, "El token no es válido o ha expirado.", request);
        }
        return unauthorized(ErrorCode.UNAUTHORIZED, "Se requiere autenticación con un token Bearer.", request);
    }

    /** Sin este método, {@link #handleUnexpected} convertiría un acceso denegado dentro de MVC en 500. */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Object> handleAccessDenied(AccessDeniedException ex, WebRequest request) {
        return build(HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN,
                "No tiene permiso para realizar esta operación.", request, List.of(), new HttpHeaders());
    }

    // ---- Entrada inválida ----------------------------------------------------------------

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<Object> handleInvalidRequest(InvalidRequestException ex, WebRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.errorCode(), ex.getMessage(), request, List.of(), new HttpHeaders());
    }

    /** URL que el firewall de Spring Security considera ambigua o peligrosa. */
    @ExceptionHandler(RequestRejectedException.class)
    public ResponseEntity<Object> handleRequestRejected(RequestRejectedException ex, WebRequest request) {
        return build(HttpStatus.BAD_REQUEST, ErrorCode.MALFORMED_REQUEST,
                defaultMessage(ErrorCode.MALFORMED_REQUEST), request, List.of(), new HttpHeaders());
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldViolation> violations = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldViolation(
                        error.getField(),
                        Objects.toString(error.getDefaultMessage(), "valor inválido")))
                .sorted(Comparator.comparing(FieldViolation::field).thenComparing(FieldViolation::message))
                .toList();
        return build(status, ErrorCode.VALIDATION_ERROR, "La solicitud contiene datos inválidos.",
                request, violations, headers);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Object> handleTypeMismatch(MethodArgumentTypeMismatchException ex, WebRequest request) {
        String message = "El parámetro '%s' tiene un formato inválido.".formatted(ex.getName());
        return build(HttpStatus.BAD_REQUEST, ErrorCode.MALFORMED_REQUEST, message, request, List.of(), new HttpHeaders());
    }

    // ---- Resto de excepciones de Spring MVC (405, 415, JSON ilegible, ruta inexistente...) ----

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, @Nullable Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        ErrorCode code = codeFor(statusCode);
        return build(statusCode, code, defaultMessage(code), request, List.of(), headers);
    }

    // ---- Cualquier otra excepción ---------------------------------------------------------

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
        log.error("Error inesperado procesando la solicitud", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR,
                defaultMessage(ErrorCode.INTERNAL_ERROR), request, List.of(), new HttpHeaders());
    }

    // ---- Utilidades -----------------------------------------------------------------------

    private ResponseEntity<Object> unauthorized(ErrorCode code, String message, WebRequest request) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        return build(HttpStatus.UNAUTHORIZED, code, message, request, List.of(), headers);
    }

    private ResponseEntity<Object> build(
            HttpStatusCode status,
            ErrorCode code,
            String message,
            WebRequest request,
            List<FieldViolation> violations,
            HttpHeaders headers) {
        ApiError body = ApiError.of(
                Instant.now(clock),
                status.value(),
                reasonPhrase(status),
                code.name(),
                message,
                requestPath(request),
                violations);
        return ResponseEntity.status(status)
                .headers(headers)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body);
    }

    private static ErrorCode codeFor(HttpStatusCode status) {
        return switch (status.value()) {
            case 404 -> ErrorCode.ENDPOINT_NOT_FOUND;
            case 405 -> ErrorCode.METHOD_NOT_ALLOWED;
            case 406, 415 -> ErrorCode.UNSUPPORTED_MEDIA_TYPE;
            default -> status.is5xxServerError() ? ErrorCode.INTERNAL_ERROR : ErrorCode.MALFORMED_REQUEST;
        };
    }

    private static String defaultMessage(ErrorCode code) {
        return switch (code) {
            case ENDPOINT_NOT_FOUND -> "El recurso solicitado no existe.";
            case METHOD_NOT_ALLOWED -> "Método HTTP no permitido para este recurso.";
            case UNSUPPORTED_MEDIA_TYPE -> "Tipo de contenido no soportado. Use application/json.";
            case INTERNAL_ERROR -> "Ocurrió un error interno. Intente nuevamente más tarde.";
            default -> "La solicitud es inválida o está mal formada.";
        };
    }

    private static String reasonPhrase(HttpStatusCode status) {
        HttpStatus resolved = HttpStatus.resolve(status.value());
        return resolved != null ? resolved.getReasonPhrase() : "Error";
    }

    private static String requestPath(WebRequest request) {
        String description = request.getDescription(false);
        return description.startsWith("uri=") ? description.substring(4) : description;
    }
}
