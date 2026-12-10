package com.biblioteca.presentacion.dto.response;

import java.time.LocalDateTime;

import com.biblioteca.persistencia.entity.EstadoReservaLibro;

/** Reserva listada dentro de su usuario (sin repetir usuario ni ejemplar). */
public record ReservaDeUsuarioResponse(
        Long id,
        LocalDateTime fechaReserva,
        LocalDateTime fechaEntrega,
        EstadoReservaLibro estado,
        DevolucionEnReservaResponse devolucion) {
}
