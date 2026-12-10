package com.biblioteca.presentacion.web;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.biblioteca.negocio.exception.RecursoNoEncontradoException;
import com.biblioteca.negocio.exception.ServicioExternoException;
import com.biblioteca.presentacion.dto.response.ApiErrorResponse;
import com.biblioteca.presentacion.dto.response.ApiValidacionErrorResponse;

/**
 * Traduce las excepciones a respuestas HTTP en un solo lugar, para todos los controllers.
 * El cuerpo siempre es {@code {"mensaje": "..."}}.
 *
 * Convención de los servicios:
 * - IllegalArgumentException: datos inválidos en la petición (400)
 * - IllegalStateException: la operación no es posible en el estado actual (409)
 * - RecursoNoEncontradoException: el recurso de la ruta no existe (404)
 * - ServicioExternoException: falló un servicio externo como Gemini (502)
 * - Errores de @Valid: 400 con {@code {"mensaje": "...", "errores": {"campo": "..."}}}
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {
        return error(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiErrorResponse> handleIllegalState(IllegalStateException ex) {
        return error(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ApiErrorResponse> handleNoEncontrado(RecursoNoEncontradoException ex) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(ServicioExternoException.class)
    public ResponseEntity<ApiErrorResponse> handleServicioExterno(ServicioExternoException ex) {
        log.warn("Fallo de servicio externo: {}", ex.getMessage());
        return error(HttpStatus.BAD_GATEWAY, "Error del asistente de IA: " + ex.getMessage());
    }

    /** Login con usuario o contraseña incorrectos. */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiErrorResponse> handleCredenciales(BadCredentialsException ex) {
        return error(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    /** Login de una cuenta deshabilitada. */
    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ApiErrorResponse> handleCuentaDeshabilitada(DisabledException ex) {
        return error(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    /**
     * Los demás errores de seguridad (por ejemplo, un @PreAuthorize denegado) se relanzan
     * para que Spring Security responda 401 o 403 como siempre, en lugar de que el
     * manejador genérico los convierta en 500.
     */
    @ExceptionHandler({ AccessDeniedException.class, AuthenticationException.class })
    public void handleSeguridad(RuntimeException ex) {
        throw ex;
    }

    /** Errores no previstos: se registran completos y al cliente no se le dan detalles internos. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleInesperado(Exception ex) {
        log.error("Error no controlado", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor");
    }

    /** Errores de @Valid en el cuerpo de la petición. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return ResponseEntity.badRequest().body(resumirErrores(ex));
    }

    /**
     * Junta los errores de validación: un mensaje por campo (ordenados por nombre de campo
     * para que la respuesta sea estable) y un resumen con todos ellos.
     */
    static ApiValidacionErrorResponse resumirErrores(MethodArgumentNotValidException ex) {
        Map<String, String> errores = new TreeMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errores.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        List<String> mensajes = new ArrayList<>(errores.values());
        ex.getBindingResult().getGlobalErrors().forEach(e -> mensajes.add(e.getDefaultMessage()));
        return new ApiValidacionErrorResponse(String.join(". ", mensajes), errores);
    }

    /**
     * Errores propios de Spring MVC (JSON mal formado, parámetro faltante, método no permitido...):
     * se mantiene su código HTTP estándar, pero con el mismo formato de cuerpo que el resto.
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {
        String mensaje = body instanceof ProblemDetail detalle && detalle.getDetail() != null
                ? detalle.getDetail()
                : ex.getMessage();
        return ResponseEntity.status(statusCode).headers(headers).body(new ApiErrorResponse(mensaje));
    }

    private ResponseEntity<ApiErrorResponse> error(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).body(new ApiErrorResponse(mensaje));
    }
}
