package com.biblioteca.presentacion.dto.response;

import java.time.LocalDateTime;

/** Devolución con su reserva y, si existe, su daño. */
public record DevolucionResponse(
        Long id,
        ReservaResumenResponse reserva,
        LocalDateTime fechaDevolucion,
        Boolean conforme,
        DanioEnDevolucionResponse danio) {
}
