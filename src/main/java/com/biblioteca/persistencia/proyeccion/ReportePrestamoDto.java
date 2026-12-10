package com.biblioteca.persistencia.proyeccion;

import java.time.LocalDateTime;

import com.biblioteca.persistencia.entity.EstadoReservaLibro;

public record ReportePrestamoDto(
        String nombresLector,
        String apellidosLector,
        String tituloLibro,
        EstadoReservaLibro estado,
        LocalDateTime fechaReserva,
        LocalDateTime fechaEntrega,
        LocalDateTime fechaDevolucion
) {
}
