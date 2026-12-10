package com.biblioteca.presentacion.dto.response;

import java.time.LocalDateTime;

/** Sanción sin su daño; se anida dentro de un daño. */
public record SancionResumenResponse(
        Long id,
        LocalDateTime fechaSancion,
        boolean cumplida) {
}
