package com.biblioteca.presentacion.dto.response;

import java.time.LocalDateTime;

/** Devolución anidada dentro de su reserva (sin repetir la reserva). */
public record DevolucionEnReservaResponse(
        Long id,
        LocalDateTime fechaDevolucion,
        Boolean conforme,
        DanioEnDevolucionResponse danio) {
}
