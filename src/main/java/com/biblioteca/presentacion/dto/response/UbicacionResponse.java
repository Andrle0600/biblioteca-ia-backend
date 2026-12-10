package com.biblioteca.presentacion.dto.response;

import java.util.List;

/** Ubicación con los ejemplares que contiene. */
public record UbicacionResponse(
        Long id,
        String estante,
        String posicion,
        List<EjemplarEnUbicacionResponse> ejemplares) {
}
