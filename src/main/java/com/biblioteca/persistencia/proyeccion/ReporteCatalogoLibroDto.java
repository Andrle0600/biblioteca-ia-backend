package com.biblioteca.persistencia.proyeccion;

import java.time.LocalDate;

public record ReporteCatalogoLibroDto(
        String titulo,
        String autor,
        String isbn,
        String genero,
        String editorial,
        LocalDate fechaPublicacion,
        Long totalEjemplares
) {
}
