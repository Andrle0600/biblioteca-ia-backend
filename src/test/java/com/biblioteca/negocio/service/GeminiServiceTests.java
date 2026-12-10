package com.biblioteca.negocio.service;

import com.biblioteca.negocio.exception.ServicioExternoException;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class GeminiServiceTests {
    private GeminiService service;
    private MockRestServiceServer server;

    @BeforeEach
    void configurar() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        service = new GeminiService(builder);
        ReflectionTestUtils.setField(service, "apiKey", "clave-solo-para-pruebas-locales");
        ReflectionTestUtils.setField(service, "modeloChat", "gemini-3.5-flash-lite");
        ReflectionTestUtils.setField(service, "modeloEmbedding", "gemini-embedding-001");
        ReflectionTestUtils.setField(service, "dimensionesEmbedding", 2);
        ReflectionTestUtils.setField(service, "thinkingBudget", -1);
        ReflectionTestUtils.setField(service, "reintentos", 1);
    }

    @Test
    void enviaEmbeddingConTipoDimensionesYClaveGoogleYNormaliza() {
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-embedding-001:embedContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "clave-solo-para-pruebas-locales"))
                .andExpect(jsonPath("$.taskType").value("RETRIEVAL_QUERY"))
                .andExpect(jsonPath("$.outputDimensionality").value(2))
                .andExpect(jsonPath("$.content.parts[0].text").value("Historia"))
                .andRespond(withSuccess("{\"embedding\":{\"values\":[3,4]}}", MediaType.APPLICATION_JSON));

        assertArrayEquals(new float[]{.6f, .8f}, service.generarEmbedding("Historia", GeminiService.TASK_RETRIEVAL_QUERY), .00001f);
        server.verify();
    }

    @Test
    void enviaChatNativoGeminiConContextoYExcluyePensamientosDeLaRespuesta() {
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"))
                .andExpect(header("x-goog-api-key", "clave-solo-para-pruebas-locales"))
                .andExpect(jsonPath("$.systemInstruction.parts[0].text").value("Catálogo real"))
                .andExpect(jsonPath("$.contents[0].role").value("user"))
                .andExpect(jsonPath("$.contents[1].role").value("model"))
                .andExpect(jsonPath("$.generationConfig.thinkingConfig").doesNotExist())
                .andRespond(withSuccess("{\"candidates\":[{\"content\":{\"parts\":[{\"thought\":true,\"text\":\"Pensamiento interno\"},{\"text\":\"Respuesta de Gemini\"}]}}]}", MediaType.APPLICATION_JSON));

        assertEquals("Respuesta de Gemini", service.generarRespuestaChat("Catálogo real", List.of(
                new GeminiService.MensajeChat("user", "Hola"), new GeminiService.MensajeChat("model", "Hola, lector"),
                new GeminiService.MensajeChat("user", "Historia"))));
        server.verify();
    }

    @Test
    void rechazaEmbeddingDeDimensionDistintaAntesDeGuardarlo() {
        server.expect(anything()).andRespond(withSuccess("{\"embedding\":{\"values\":[1]}}", MediaType.APPLICATION_JSON));
        assertThrows(ServicioExternoException.class, () -> service.generarEmbedding("Historia", GeminiService.TASK_RETRIEVAL_QUERY));
        server.verify();
    }

    @Test
    void claveInvalidaSeInformaSinUsarOtroProveedor() {
        server.expect(anything()).andRespond(withStatus(HttpStatus.BAD_REQUEST).body("API_KEY_INVALID"));
        var error = assertThrows(ServicioExternoException.class, () -> service.generarRespuestaChat("", List.of(new GeminiService.MensajeChat("user", "Hola"))));
        assertTrue(error.getMessage().contains("Gemini chat (HTTP 400)"));
        server.verify();
    }

    @Test
    void sinClaveNoRealizaPeticiones() {
        ReflectionTestUtils.setField(service, "apiKey", "");
        assertThrows(ServicioExternoException.class, () -> service.generarEmbedding("Hola", GeminiService.TASK_RETRIEVAL_QUERY));
        server.verify();
    }
}
