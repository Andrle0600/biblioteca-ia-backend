package com.biblioteca.presentacion.dto.response;

import java.time.LocalDateTime;

/** Devolución sin su daño; se anida dentro de un daño. */
public record DevolucionResumenResponse(
        Long id,
        ReservaResumenResponse reserva,
        LocalDateTime fechaDevolucion,
        Boolean conforme) {
}
