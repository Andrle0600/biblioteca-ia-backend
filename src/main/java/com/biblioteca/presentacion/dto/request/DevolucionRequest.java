package com.biblioteca.presentacion.dto.request;

public record DevolucionRequest(
        boolean conforme,
        String descripcionDanio,
        boolean grave
) {
}
