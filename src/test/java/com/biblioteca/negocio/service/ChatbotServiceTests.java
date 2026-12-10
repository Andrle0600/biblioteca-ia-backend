package com.biblioteca.negocio.service;

import com.biblioteca.negocio.exception.ServicioExternoException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import com.biblioteca.persistencia.entity.*;
import com.biblioteca.persistencia.repository.*;
import com.biblioteca.persistencia.vector.LibroVectorStore;
import com.biblioteca.persistencia.vector.PerfilVectorStore;
import com.biblioteca.persistencia.vector.VectorUtils;

@ExtendWith(MockitoExtension.class)
class ChatbotServiceTests {
    @Mock ChatInteraccionRepository chatRepository;
    @Mock ReservaLibroRepository reservaRepository;
    @Mock LibroRepository libroRepository;
    @Mock LibroVectorStore libroVectorStore;
    @Mock PerfilVectorStore perfilVectorStore;
    @Mock GeminiService geminiService;
    @InjectMocks ChatbotService service;
    private final User usuario = new User();
    private final float[] vector = {1f, 0f};
    private final LibroVectorStore.LibroSimilar candidato =
            new LibroVectorStore.LibroSimilar(2L, "Historia del Perú", "Autor", "Historia", "Texto", .8);

    @BeforeEach
    void configurar() {
        usuario.setId(10L);
        ReflectionTestUtils.setField(service, "numCandidatos", 6);
        ReflectionTestUtils.setField(service, "pesoMensaje", 0.6);
    }

    @Test
    void geminiGeneraEmbeddingYRespuestaYConservaHistorial() {
        when(geminiService.generarEmbedding("Historia", GeminiService.TASK_RETRIEVAL_QUERY)).thenReturn(vector);
        when(libroVectorStore.buscarSimilares(vector, 6, List.of(), true)).thenReturn(List.of(candidato));
        when(geminiService.generarRespuestaChat(anyString(), anyList())).thenReturn("Respuesta de Gemini");
        when(chatRepository.findByUser(eq(usuario), any(Pageable.class))).thenReturn(List.of(
                new ChatInteraccion(usuario, ChatInteraccion.ROL_USUARIO, "Intento sin respuesta"),
                new ChatInteraccion(usuario, ChatInteraccion.ROL_ASISTENTE, "Respuesta anterior"),
                new ChatInteraccion(usuario, ChatInteraccion.ROL_USUARIO, "Pregunta anterior")));

        var respuesta = service.conversar(usuario, "Historia");

        assertEquals("Respuesta de Gemini", respuesta.getRespuesta());
        assertEquals(2L, respuesta.getLibrosSugeridos().get(0).getId());
        assertEquals(.8, respuesta.getLibrosSugeridos().get(0).getSimilitud());
        verify(geminiService).generarRespuestaChat(contains("Historia del Perú"), eq(List.of(
                new GeminiService.MensajeChat("user", "Pregunta anterior"),
                new GeminiService.MensajeChat("model", "Respuesta anterior"),
                new GeminiService.MensajeChat("user", "Historia"))));
        ArgumentCaptor<ChatInteraccion> mensajes = ArgumentCaptor.forClass(ChatInteraccion.class);
        verify(chatRepository, times(2)).save(mensajes.capture());
        assertEquals(List.of("Historia", "Respuesta de Gemini"),
                mensajes.getAllValues().stream().map(ChatInteraccion::getContenido).toList());
    }

    @Test
    void combinaPerfilYExcluyeReservasPreviasDeLaBusqueda() {
        Libro leido = libro(1L, "Ya reservado");
        Ejemplar ejemplar = new Ejemplar();
        ejemplar.setLibro(leido);
        Reserva reserva = new Reserva();
        reserva.setEjemplar(ejemplar);
        when(reservaRepository.findByUser(usuario)).thenReturn(List.of(reserva));
        when(geminiService.generarEmbedding("Historia", GeminiService.TASK_RETRIEVAL_QUERY)).thenReturn(vector);
        when(perfilVectorStore.obtenerPorUsuario(10L)).thenReturn(new float[]{0f, 1f});
        when(libroVectorStore.buscarSimilares(any(float[].class), eq(6), eq(List.of(1L)), eq(true)))
                .thenReturn(List.of(candidato));
        when(geminiService.generarRespuestaChat(anyString(), anyList())).thenReturn("Respuesta");

        service.conversar(usuario, "Historia");

        ArgumentCaptor<float[]> consulta = ArgumentCaptor.forClass(float[].class);
        verify(libroVectorStore).buscarSimilares(consulta.capture(), eq(6), eq(List.of(1L)), eq(true));
        assertArrayEquals(VectorUtils.normalizar(new float[]{.6f, .4f}), consulta.getValue(), .00001f);
        verify(geminiService).generarRespuestaChat(contains("Historial de lecturas del usuario: Ya reservado"), anyList());
    }

    @Test
    void ampliaBusquedaVectorialSiNoHayEjemplaresDisponibles() {
        when(geminiService.generarEmbedding("Historia", GeminiService.TASK_RETRIEVAL_QUERY)).thenReturn(vector);
        when(libroVectorStore.buscarSimilares(vector, 6, List.of(), true)).thenReturn(List.of());
        when(libroVectorStore.buscarSimilares(vector, 6, List.of(), false)).thenReturn(List.of(candidato));
        when(geminiService.generarRespuestaChat(anyString(), anyList())).thenReturn("Respuesta");

        assertEquals(1, service.conversar(usuario, "Historia").getLibrosSugeridos().size());
        verify(libroVectorStore).buscarSimilares(vector, 6, List.of(), true);
        verify(libroVectorStore).buscarSimilares(vector, 6, List.of(), false);
    }

    @Test
    void informaSiFaltaGenerarEmbeddingsDelCatalogo() {
        when(geminiService.generarEmbedding("Historia", GeminiService.TASK_RETRIEVAL_QUERY)).thenReturn(vector);
        when(libroRepository.count()).thenReturn(5L);

        var error = assertThrows(ServicioExternoException.class, () -> service.conversar(usuario, "Historia"));

        assertTrue(error.getMessage().contains("/api/chat/embeddings/regenerar"));
        verify(geminiService, never()).generarRespuestaChat(anyString(), anyList());
        verify(chatRepository, times(1)).save(any(ChatInteraccion.class));
    }

    @Test
    void catalogoVacioNoAgregaLibrosInventados() {
        when(geminiService.generarEmbedding("Hola", GeminiService.TASK_RETRIEVAL_QUERY)).thenReturn(vector);
        when(geminiService.generarRespuestaChat(anyString(), anyList())).thenReturn("No hay libros");

        assertTrue(service.conversar(usuario, "Hola").getLibrosSugeridos().isEmpty());
        verify(geminiService).generarRespuestaChat(contains("no hay libros para recomendar"), anyList());
    }

    @Test
    void regeneraDocumentosConGeminiYGuardaVectoresEnLaBase() {
        when(libroRepository.findAll()).thenReturn(List.of(libro(1L, "Historia"), new Libro()));
        when(geminiService.generarEmbedding("Historia.", GeminiService.TASK_RETRIEVAL_DOCUMENT)).thenReturn(vector);

        assertEquals(1, service.regenerarEmbeddingsLibros());
        verify(libroVectorStore).guardar(1L, vector);
        verify(geminiService, never()).generarRespuestaChat(anyString(), anyList());
    }

    private Libro libro(Long id, String titulo) {
        Libro libro = new Libro();
        libro.setId(id);
        libro.setTitulo(titulo);
        return libro;
    }
}
