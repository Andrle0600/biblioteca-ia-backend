package com.biblioteca.negocio.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import tools.jackson.databind.JsonNode;
import com.biblioteca.negocio.exception.ServicioExternoException;
import com.biblioteca.persistencia.vector.VectorUtils;

/**
 * Cliente de la API de Google Gemini (Generative Language API).
 * Se usa RestClient (nativo de Spring) para no agregar dependencias extra.
 */
@Service
public class GeminiService {

    public static final String TASK_RETRIEVAL_DOCUMENT = "RETRIEVAL_DOCUMENT";
    public static final String TASK_RETRIEVAL_QUERY = "RETRIEVAL_QUERY";

    private static final String BASE_URL = "https://generativelanguage.googleapis.com/v1beta";

    @Value("${gemini.api-key:}")
    private String apiKey;

    @Value("${gemini.chat.model:gemini-3.5-flash-lite}")
    private String modeloChat;

    /** Modelo de respaldo si el principal esta saturado (503). Vacio = sin respaldo. */
    @Value("${gemini.chat.fallback-model:}")
    private String modeloChatAlternativo;

    @Value("${gemini.embedding.model:gemini-embedding-001}")
    private String modeloEmbedding;

    @Value("${gemini.embedding.dimensions:1536}")
    private int dimensionesEmbedding;

    /** -1 omite thinkingBudget: los modelos recientes administran su razonamiento. */
    @Value("${gemini.thinking.budget:-1}")
    private int thinkingBudget;

    /** Intentos ante errores transitorios de la API (503 alta demanda / 429 cuota). */
    @Value("${gemini.reintentos:3}")
    private int reintentos;

    private final RestClient restClient;

    public GeminiService() {
        this(RestClient.builder());
    }

    GeminiService(RestClient.Builder builder) {
        this.restClient = builder.baseUrl(BASE_URL).build();
    }

    /** Mensaje de chat con rol de Gemini ("user" o "model"). */
    public record MensajeChat(String rol, String texto) {
    }

    /** Genera el embedding (vector) de un texto con el modelo de embeddings de Gemini. */
    public float[] generarEmbedding(String texto, String taskType) {
        validarApiKey();

        Map<String, Object> body = new HashMap<>();
        body.put("content", Map.of("parts", List.of(Map.of("text", texto))));
        if (taskType != null && !taskType.isBlank()) {
            body.put("taskType", taskType);
        }
        if (dimensionesEmbedding > 0) {
            body.put("outputDimensionality", dimensionesEmbedding);
        }

        JsonNode respuesta = postConReintentos("/models/" + modeloEmbedding + ":embedContent", body, "embeddings");

        if (respuesta == null || respuesta.path("embedding").path("values").isMissingNode()) {
            throw new ServicioExternoException("La respuesta de embeddings de Gemini no contiene valores");
        }
        JsonNode valores = respuesta.path("embedding").path("values");
        if (!valores.isArray() || valores.isEmpty()
                || (dimensionesEmbedding > 0 && valores.size() != dimensionesEmbedding)) {
            throw new ServicioExternoException("Gemini devolvió un embedding vacío o con dimensiones incompatibles");
        }
        float[] vector = new float[valores.size()];
        for (int i = 0; i < valores.size(); i++) {
            if (!valores.get(i).isNumber() || !Double.isFinite(valores.get(i).asDouble())) {
                throw new ServicioExternoException("Gemini devolvió un embedding con valores inválidos");
            }
            vector[i] = (float) valores.get(i).asDouble();
        }
        return VectorUtils.normalizar(vector);
    }

    /**
     * Genera una respuesta de chat con el modelo de Gemini.
     * El último mensaje del historial debe ser el mensaje nuevo del usuario.
     */
    public String generarRespuestaChat(String instruccionSistema, List<MensajeChat> historial) {
        validarApiKey();

        List<Map<String, Object>> contenidos = new ArrayList<>();
        for (MensajeChat mensaje : historial) {
            contenidos.add(Map.of(
                    "role", mensaje.rol(),
                    "parts", List.of(Map.of("text", mensaje.texto()))));
        }

        Map<String, Object> body = new HashMap<>();
        if (instruccionSistema != null && !instruccionSistema.isBlank()) {
            body.put("systemInstruction", Map.of("parts", List.of(Map.of("text", instruccionSistema))));
        }
        body.put("contents", contenidos);
        Map<String, Object> generationConfig = new HashMap<>();
        generationConfig.put("temperature", 0.7);
        generationConfig.put("maxOutputTokens", 4096);
        if (thinkingBudget >= 0) {
            // Ajuste opcional para modelos que admiten presupuestos numéricos.
            generationConfig.put("thinkingConfig", Map.of("thinkingBudget", thinkingBudget));
        }
        body.put("generationConfig", generationConfig);

        JsonNode respuesta;
        try {
            respuesta = postConReintentos("/models/" + modeloChat + ":generateContent", body, "chat");
        } catch (ServicioExternoException e) {
            // Si el modelo principal esta saturado (503 alta demanda), se intenta con el respaldo
            if (modeloChatAlternativo == null || modeloChatAlternativo.isBlank()
                    || !e.getMessage().contains("503")) {
                throw e;
            }
            respuesta = postConReintentos("/models/" + modeloChatAlternativo + ":generateContent", body, "chat");
        }

        if (respuesta == null || respuesta.path("candidates").isMissingNode() || respuesta.path("candidates").isEmpty()) {
            String motivo = respuesta == null
                    ? "sin respuesta"
                    : respuesta.path("promptFeedback").path("blockReason").asText("sin candidatos");
            throw new ServicioExternoException("Gemini no generó respuesta (" + motivo + ")");
        }
        JsonNode partes = respuesta.path("candidates").get(0).path("content").path("parts");
        StringBuilder texto = new StringBuilder();
        if (partes.isArray()) {
            for (JsonNode parte : partes) {
                if (!parte.path("thought").asBoolean(false)) {
                    texto.append(parte.path("text").asText(""));
                }
            }
        }
        if (texto.toString().isBlank()) {
            throw new ServicioExternoException("Gemini generó una respuesta vacía");
        }
        return texto.toString().trim();
    }

    /**
     * Realiza un POST a la API de Gemini con reintentos automáticos ante errores
     * transitorios (503 alta demanda, 429 cuota) con espera progresiva entre intentos.
     */
    private JsonNode postConReintentos(String uri, Map<String, Object> body, String operacion) {
        for (int intento = 1; intento <= reintentos; intento++) {
            try {
                return restClient.post()
                        .uri(uri)
                        .header("x-goog-api-key", apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(JsonNode.class);
            } catch (RestClientResponseException e) {
                int codigo = e.getStatusCode().value();
                if ((codigo == 503 || codigo == 429) && intento < reintentos) {
                    try {
                        Thread.sleep(2000L * intento);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new ServicioExternoException("Llamada a Gemini interrumpida", ie);
                    }
                    continue;
                }
                throw new ServicioExternoException("Error llamando a Gemini " + operacion + " (HTTP "
                        + codigo + "): " + recortar(e.getResponseBodyAsString(), 300));
            }
        }
        throw new ServicioExternoException("Error llamando a Gemini " + operacion
                + " tras " + reintentos + " intentos");
    }

    private void validarApiKey() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new ServicioExternoException(
                    "Falta la API key de Gemini. Configura la variable de entorno GEMINI_API_KEY "
                            + "(o la propiedad gemini.api-key).");
        }
    }

    private String recortar(String texto, int max) {
        if (texto == null) {
            return "";
        }
        return texto.length() <= max ? texto : texto.substring(0, max) + "...";
    }
}
