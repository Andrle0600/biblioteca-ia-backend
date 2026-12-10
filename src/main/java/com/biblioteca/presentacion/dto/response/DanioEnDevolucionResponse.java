package com.biblioteca.presentacion.dto.response;

/** Daño anidado dentro de su devolución (sin repetir la devolución). */
public record DanioEnDevolucionResponse(
        Long id,
        String descripcion,
        boolean grave,
        SancionResumenResponse sancion) {
}
