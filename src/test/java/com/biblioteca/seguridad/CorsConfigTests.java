package com.biblioteca.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

class CorsConfigTests {

    private final SecurityConfig config = new SecurityConfig(
            mock(JwtAuthenticationFilter.class), mock(CustomUserDetailsService.class));

    private CorsConfiguration configuracionPara(String... origenes) {
        CorsConfigurationSource fuente = config.corsConfigurationSource(origenes);
        return fuente.getCorsConfiguration(new MockHttpServletRequest("GET", "/api/libros"));
    }

    @Test
    void leeLosDominiosDeLaPropiedadIgnorandoEspaciosYVacios() {
        // "a, b,," en la propiedad llega como ["a", " b", "", ""]
        CorsConfiguration cors = configuracionPara("http://localhost:4200", " https://andrle0600.github.io", "", "");
        assertEquals(List.of("http://localhost:4200", "https://andrle0600.github.io"), cors.getAllowedOrigins());
    }

    @Test
    void permiteElFrontendYRechazaOtrosDominios() {
        CorsConfiguration cors = configuracionPara("http://localhost:4200");
        assertEquals("http://localhost:4200", cors.checkOrigin("http://localhost:4200"));
        assertNull(cors.checkOrigin("https://sitio-ajeno.com"));
        assertTrue(cors.getAllowCredentials());
    }

    @Test
    void exponeContentDispositionParaLosReportesExcel() {
        assertEquals(List.of(HttpHeaders.CONTENT_DISPOSITION), configuracionPara("http://localhost:4200").getExposedHeaders());
    }
}
