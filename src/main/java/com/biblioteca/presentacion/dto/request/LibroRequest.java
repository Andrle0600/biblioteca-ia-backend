package com.biblioteca.presentacion.dto.request;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LibroRequest(
        Long id,

        @NotBlank(message = "El título del libro es obligatorio")
        @Size(max = 255, message = "El título no puede superar 255 caracteres")
        String titulo,

        @Size(max = 255, message = "El autor no puede superar 255 caracteres")
        String autor,

        /** ISBN-10 o ISBN-13, con o sin guiones (misma regla que el formulario del frontend). */
        @Pattern(regexp = "^(?=(?:\\D*\\d){10}(?:(?:\\D*\\d){3})?$)[\\d-]+$",
                message = "El ISBN debe tener 10 o 13 dígitos (puede incluir guiones)")
        String isbn,

        @Size(max = 255, message = "La editorial no puede superar 255 caracteres")
        String editorial,

        @Size(max = 255, message = "El género no puede superar 255 caracteres")
        String genero,

        LocalDate fechaPublicacion,
        String descripcion,
        String imagenUrl,

        @Size(max = 255, message = "El slug no puede superar 255 caracteres")
        String slug) {
}
