package com.biblioteca.presentacion.dto.response;

/** Daño con su devolución y, si existe, su sanción. */
public record DanioResponse(
        Long id,
        DevolucionResumenResponse devolucion,
        String descripcion,
        boolean grave,
        SancionResumenResponse sancion) {
}
