package com.biblioteca.presentacion.dto.response;

/** Ubicación sin sus ejemplares; se anida dentro de un ejemplar. */
public record UbicacionResumenResponse(
        Long id,
        String estante,
        String posicion) {
}
