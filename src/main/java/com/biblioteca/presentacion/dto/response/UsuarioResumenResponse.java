package com.biblioteca.presentacion.dto.response;

import java.util.Date;

/** Datos públicos de un usuario (sin contraseña, estado, roles ni reservas). */
public record UsuarioResumenResponse(
        Long id,
        String username,
        String dni,
        String telefono,
        String nombres,
        String apellidos,
        String direccion,
        Date fechaNacimiento,
        String genero) {
}
