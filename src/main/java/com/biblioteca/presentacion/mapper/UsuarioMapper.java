package com.biblioteca.presentacion.mapper;

import static com.biblioteca.presentacion.mapper.MapperUtils.lista;
import static com.biblioteca.presentacion.mapper.MapperUtils.siExiste;

import java.util.List;

import com.biblioteca.persistencia.entity.Role;
import com.biblioteca.persistencia.entity.User;
import com.biblioteca.presentacion.dto.response.RolResponse;
import com.biblioteca.presentacion.dto.response.UsuarioResponse;
import com.biblioteca.presentacion.dto.response.UsuarioResumenResponse;

public final class UsuarioMapper {

    private UsuarioMapper() {
    }

    public static UsuarioResponse toResponse(User user) {
        return siExiste(user, u -> new UsuarioResponse(
                u.getId(), u.getUsername(), u.isEnabled(), u.getDni(), u.getTelefono(),
                u.getNombres(), u.getApellidos(), u.getDireccion(), u.getFechaNacimiento(), u.getGenero(),
                lista(u.getReservas(), ReservaMapper::toDeUsuario),
                lista(u.getRoles(), UsuarioMapper::toRol)));
    }

    public static List<UsuarioResponse> toResponseList(List<User> usuarios) {
        return lista(usuarios, UsuarioMapper::toResponse);
    }

    public static UsuarioResumenResponse toResumen(User user) {
        return siExiste(user, u -> new UsuarioResumenResponse(
                u.getId(), u.getUsername(), u.getDni(), u.getTelefono(), u.getNombres(),
                u.getApellidos(), u.getDireccion(), u.getFechaNacimiento(), u.getGenero()));
    }

    private static RolResponse toRol(Role rol) {
        return new RolResponse(rol.getId(), rol.getName());
    }
}
