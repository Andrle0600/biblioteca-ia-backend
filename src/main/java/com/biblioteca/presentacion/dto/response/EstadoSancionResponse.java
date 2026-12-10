package com.biblioteca.presentacion.dto.response;

public record EstadoSancionResponse(
        boolean sancionado,
        int cantidadPendientes
) {
}
