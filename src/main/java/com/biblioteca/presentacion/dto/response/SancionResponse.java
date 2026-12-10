package com.biblioteca.presentacion.dto.response;

import java.time.LocalDateTime;

/** Sanción con el daño que la originó. */
public record SancionResponse(
        Long id,
        DanioResumenResponse danio,
        LocalDateTime fechaSancion,
        boolean cumplida) {
}
