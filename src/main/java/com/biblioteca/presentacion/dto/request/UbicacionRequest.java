package com.biblioteca.presentacion.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UbicacionRequest(
        Long id,

        @NotBlank(message = "El estante es obligatorio")
        @Size(max = 255, message = "El estante no puede superar 255 caracteres")
        String estante,

        @NotBlank(message = "La posición es obligatoria")
        @Size(max = 255, message = "La posición no puede superar 255 caracteres")
        String posicion) {
}
