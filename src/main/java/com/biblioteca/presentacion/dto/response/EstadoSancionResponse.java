package com.biblioteca.presentacion.dto;

public record EstadoSancionResponse(
        boolean sancionado,
        int cantidadPendientes
) {
}
