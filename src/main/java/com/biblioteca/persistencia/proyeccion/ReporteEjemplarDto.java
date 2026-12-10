package com.biblioteca.persistencia.proyeccion;

import com.biblioteca.persistencia.entity.EstadoEjemplar;

public record ReporteEjemplarDto(
        String codigoEjemplar,
        String tituloLibro,
        EstadoEjemplar estado,
        String estante,
        String posicion,
        Long vecesPrestado,
        Long daniosRegistrados
) {
}
