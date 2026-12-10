package com.biblioteca.presentacion.web;

import java.util.List;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.negocio.dto.ChatResponse;
import com.biblioteca.negocio.exception.RecursoNoEncontradoException;
import com.biblioteca.negocio.service.ChatbotService;
import com.biblioteca.negocio.service.UsuarioService;
import com.biblioteca.persistencia.entity.User;
import com.biblioteca.presentacion.dto.request.ChatRequest;
import com.biblioteca.presentacion.dto.response.ChatMensajeResponse;
import com.biblioteca.presentacion.mapper.ChatMapper;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatApiController {

    private final ChatbotService chatbotService;

    private final UsuarioService usuarioService;

    /** Envía un mensaje al chatbot y devuelve su respuesta con los libros sugeridos. */
    @PostMapping("/mensaje")
    public ResponseEntity<ChatResponse> enviarMensaje(@Valid @RequestBody ChatRequest request, Authentication authentication) {
        User usuario = usuarioActual(authentication);
        return ResponseEntity.ok(chatbotService.conversar(usuario, request.getMensaje().trim()));
    }

    /** Historial de chat del usuario autenticado. */
    @GetMapping("/historial")
    public ResponseEntity<List<ChatMensajeResponse>> historial(Authentication authentication,
                                        @RequestParam(name = "limite", defaultValue = "30") int limite) {
        User usuario = usuarioActual(authentication);
        return ResponseEntity.ok(ChatMapper.toResponseList(
                chatbotService.obtenerHistorial(usuario, Math.min(Math.max(limite, 1), 100))));
    }

    /** Regenera los embeddings de todos los libros del catálogo (solo ADMIN). */
    @PostMapping("/embeddings/regenerar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> regenerarEmbeddings() {
        int actualizados = chatbotService.regenerarEmbeddingsLibros();
        return ResponseEntity.ok("Embeddings regenerados: " + actualizados + " libros");
    }

    private User usuarioActual(Authentication authentication) {
        String username = authentication.getName();
        return usuarioService.buscarPorUsername(username)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado: " + username));
    }
}
