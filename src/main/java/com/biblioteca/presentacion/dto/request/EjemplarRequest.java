package com.biblioteca.presentacion.dto.request;

import com.biblioteca.persistencia.entity.EstadoEjemplar;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos de un ejemplar. Que el libro y la ubicación sean obligatorios al crear
 * (y opcionales al editar) lo valida EjemplarService.
 */
public record EjemplarRequest(
        Long id,

        @NotBlank(message = "El código del ejemplar es obligatorio")
        @Size(max = 255, message = "El código del ejemplar no puede superar 255 caracteres")
        String codigoEjemplar,

        EstadoEjemplar estado,
        ReferenciaIdRequest libro,
        ReferenciaIdRequest ubicacion) {
}
