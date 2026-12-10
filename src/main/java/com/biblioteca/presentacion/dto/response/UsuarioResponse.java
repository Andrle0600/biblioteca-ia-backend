package com.biblioteca.presentacion.dto.response;

import java.util.Date;
import java.util.List;

/** Usuario completo para administración, con sus reservas y roles (nunca la contraseña). */
public record UsuarioResponse(
        Long id,
        String username,
        boolean enabled,
        String dni,
        String telefono,
        String nombres,
        String apellidos,
        String direccion,
        Date fechaNacimiento,
        String genero,
        List<ReservaDeUsuarioResponse> reservas,
        List<RolResponse> roles) {
}
