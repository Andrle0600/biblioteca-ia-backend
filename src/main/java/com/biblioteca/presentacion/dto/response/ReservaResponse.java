package com.biblioteca.presentacion.dto.response;

import java.time.LocalDateTime;

import com.biblioteca.persistencia.entity.EstadoReservaLibro;

/** Reserva con usuario, ejemplar y, si existe, su devolución. */
public record ReservaResponse(
        Long id,
        UsuarioResumenResponse user,
        EjemplarResponse ejemplar,
        LocalDateTime fechaReserva,
        LocalDateTime fechaEntrega,
        EstadoReservaLibro estado,
        DevolucionEnReservaResponse devolucion) {
}
