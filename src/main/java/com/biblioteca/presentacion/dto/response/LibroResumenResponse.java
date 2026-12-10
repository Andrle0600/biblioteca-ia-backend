package com.biblioteca.presentacion.dto.response;

import java.time.LocalDate;

/** Libro sin sus ejemplares; se anida dentro de otros recursos. */
public record LibroResumenResponse(
        Long id,
        String titulo,
        String autor,
        String isbn,
        String editorial,
        String genero,
        LocalDate fechaPublicacion,
        String descripcion,
        String imagenUrl,
        String slug) {
}
