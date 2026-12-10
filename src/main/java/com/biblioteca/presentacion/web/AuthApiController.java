package com.biblioteca.presentacion.web;

import java.nio.charset.StandardCharsets;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.negocio.dto.AuthResponse;
import com.biblioteca.negocio.dto.LoginRequest;
import com.biblioteca.negocio.dto.RegisterRequest;
import com.biblioteca.negocio.service.AuthService;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthApiController {

    private static final MediaType TEXTO = new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8);

    private final AuthService authService;

    /** Los errores (401 credenciales, 403 cuenta deshabilitada) los resuelve ApiExceptionHandler. */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest loginRequest) {
        return ResponseEntity.ok(authService.login(loginRequest));
    }

    @PostMapping("/registrar")
    public ResponseEntity<String> registrar(@Valid @RequestBody RegisterRequest registerRequest) {
        return ResponseEntity.ok(authService.registrar(registerRequest));
    }

    /**
     * Excepción a la respuesta JSON general: el frontend consume /registrar como texto
     * (responseType: 'text') y muestra el mensaje tal cual, por ejemplo "El DNI ya se encuentra registrado".
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> datosDeRegistroInvalidos(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().contentType(TEXTO).body(ex.getMessage());
    }

    /** Errores de @Valid, también como texto por el mismo motivo. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<String> camposInvalidos(MethodArgumentNotValidException ex) {
        return ResponseEntity.badRequest().contentType(TEXTO)
                .body(ApiExceptionHandler.resumirErrores(ex).mensaje());
    }
}
