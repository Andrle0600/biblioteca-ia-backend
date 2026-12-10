package com.biblioteca.presentacion.dto.response;

/** Daño sin su sanción; se anida dentro de una sanción. */
public record DanioResumenResponse(
        Long id,
        DevolucionResumenResponse devolucion,
        String descripcion,
        boolean grave) {
}
