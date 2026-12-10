package com.biblioteca.presentacion.dto;

public record DevolucionRequest(
        boolean conforme,
        String descripcionDanio,
        boolean grave
) {
}
