package com.biblioteca.presentacion.dto.response;

import com.biblioteca.persistencia.entity.EstadoEjemplar;

/** Ejemplar listado dentro de su ubicación (sin repetir la ubicación). */
public record EjemplarEnUbicacionResponse(
        Long id,
        String codigoEjemplar,
        EstadoEjemplar estado,
        LibroResumenResponse libro) {
}
