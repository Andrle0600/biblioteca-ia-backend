package com.biblioteca.presentacion.dto.response;

import java.time.LocalDate;
import java.util.List;

/** Libro con sus ejemplares. */
public record LibroResponse(
        Long id,
        String titulo,
        String autor,
        String isbn,
        String editorial,
        String genero,
        LocalDate fechaPublicacion,
        String descripcion,
        String imagenUrl,
        String slug,
        List<EjemplarResponse> ejemplares) {
}
