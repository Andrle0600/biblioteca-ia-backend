package com.biblioteca.presentacion.dto.response;

import java.util.Map;

/**
 * Error de validación: {@code mensaje} resume todos los errores (igual que ApiErrorResponse)
 * y {@code errores} indica el mensaje de cada campo, para marcarlo en el formulario.
 */
public record ApiValidacionErrorResponse(String mensaje, Map<String, String> errores) {
}
