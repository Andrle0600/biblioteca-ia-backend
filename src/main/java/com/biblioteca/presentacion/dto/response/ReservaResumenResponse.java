package com.biblioteca.presentacion.dto.response;

import java.time.LocalDateTime;

import com.biblioteca.persistencia.entity.EstadoReservaLibro;

/** Reserva sin su devolución; se anida dentro de una devolución. */
public record ReservaResumenResponse(
        Long id,
        UsuarioResumenResponse user,
        EjemplarResponse ejemplar,
        LocalDateTime fechaReserva,
        LocalDateTime fechaEntrega,
        EstadoReservaLibro estado) {
}
