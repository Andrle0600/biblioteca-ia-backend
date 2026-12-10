package com.biblioteca.presentacion.web;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.negocio.dto.RegisterRequest;
import com.biblioteca.negocio.exception.RecursoNoEncontradoException;
import com.biblioteca.negocio.exception.ServicioExternoException;
import com.biblioteca.negocio.service.AuthService;

class ApiExceptionHandlerTests {

    @RestController
    static class ControladorDePrueba {
        @GetMapping("/argumento") void argumento() { throw new IllegalArgumentException("El título del libro es obligatorio"); }
        @GetMapping("/estado") void estado() { throw new IllegalStateException("El ejemplar no está disponible para reservar"); }
        @GetMapping("/no-encontrado") void noEncontrado() { throw new RecursoNoEncontradoException("Reserva no encontrada"); }
        @GetMapping("/externo") void externo() { throw new ServicioExternoException("HTTP 503"); }
        @GetMapping("/credenciales") void credenciales() { throw new BadCredentialsException("Credenciales incorrectas"); }
        @GetMapping("/deshabilitada") void deshabilitada() { throw new DisabledException("Cuenta deshabilitada"); }
        @GetMapping("/denegado") void denegado() { throw new AccessDeniedException("Acceso denegado"); }
        @GetMapping("/inesperado") void inesperado() { throw new NullPointerException("detalle interno"); }
        @PostMapping("/json") void json(@RequestBody Object cuerpo) { }
    }

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new ControladorDePrueba())
            .setControllerAdvice(new ApiExceptionHandler())
            .build();

    @Test
    void datosInvalidosDevuelve400() throws Exception {
        mvc.perform(get("/argumento"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El título del libro es obligatorio"));
    }

    @Test
    void estadoInvalidoDevuelve409() throws Exception {
        mvc.perform(get("/estado"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El ejemplar no está disponible para reservar"));
    }

    @Test
    void recursoNoEncontradoDevuelve404() throws Exception {
        mvc.perform(get("/no-encontrado"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Reserva no encontrada"));
    }

    @Test
    void servicioExternoDevuelve502() throws Exception {
        mvc.perform(get("/externo"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.mensaje").value("Error del asistente de IA: HTTP 503"));
    }

    @Test
    void erroresDeLogin() throws Exception {
        mvc.perform(get("/credenciales")).andExpect(status().isUnauthorized());
        mvc.perform(get("/deshabilitada")).andExpect(status().isForbidden());
    }

    @Test
    void accesoDenegadoSeRelanzaParaSpringSecurity() {
        // Fuera de la cadena de filtros la excepción sale del dispatcher; en la aplicación
        // real la convierte en 401/403 el ExceptionTranslationFilter de Spring Security.
        Exception e = assertThrows(Exception.class, () -> mvc.perform(get("/denegado")));
        assertInstanceOf(AccessDeniedException.class, e.getCause());
    }

    @Test
    void errorInesperadoDevuelve500SinDetallesInternos() throws Exception {
        mvc.perform(get("/inesperado"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.mensaje").value("Error interno del servidor"));
    }

    @Test
    void jsonMalFormadoDevuelve400ConElMismoFormato() throws Exception {
        mvc.perform(post("/json").contentType(MediaType.APPLICATION_JSON).content("{malo"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").exists());
    }

    @Test
    void registroInvalidoDevuelveTextoPlanoParaElFrontend() throws Exception {
        AuthService authService = mock(AuthService.class);
        when(authService.registrar(any(RegisterRequest.class)))
                .thenThrow(new IllegalArgumentException("El DNI ya se encuentra registrado"));
        AuthApiController controller = new AuthApiController(authService);
        MockMvc authMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ApiExceptionHandler())
                .build();

        String registroValido = """
                {"dni": "12345678", "nombres": "Ana", "apellidos": "Pérez", "fechaNacimiento": "2000-01-15",
                 "genero": "F", "username": "ana@correo.com", "telefono": "987654321",
                 "direccion": "Av. Lima 123", "password": "secreta"}
                """;
        authMvc.perform(post("/api/auth/registrar").contentType(MediaType.APPLICATION_JSON).content(registroValido))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(content().string("El DNI ya se encuentra registrado"));
    }
}
