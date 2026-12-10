package com.biblioteca.presentacion.dto.response;

import com.biblioteca.persistencia.entity.EstadoEjemplar;

/** Ejemplar con su ubicación y su libro. */
public record EjemplarResponse(
        Long id,
        String codigoEjemplar,
        EstadoEjemplar estado,
        UbicacionResumenResponse ubicacion,
        LibroResumenResponse libro) {
}
