package com.biblioteca.persistencia.proyeccion;

import java.time.LocalDateTime;

import com.biblioteca.persistencia.entity.EstadoEjemplar;

public record ReporteDevolucionDto(
        String nombresLector,
        String apellidosLector,
        String telefonoLector,
        String correoLector,
        String tituloLibro,
        String codigoEjemplar,
        EstadoEjemplar estadoActualEjemplar,
        LocalDateTime fechaEntrega,
        LocalDateTime fechaDevolucion,
        Boolean conforme,
        Boolean danioGrave,
        Boolean sancionCumplida,
        LocalDateTime fechaSancion
) {
}
