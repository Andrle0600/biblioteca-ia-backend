package com.biblioteca.presentacion.dto.response;

import java.time.LocalDateTime;

/** Mensaje del historial de chat. */
public record ChatMensajeResponse(
        Long id,
        UsuarioResumenResponse user,
        String rolMensaje,
        String contenido,
        LocalDateTime fechaHora) {
}
