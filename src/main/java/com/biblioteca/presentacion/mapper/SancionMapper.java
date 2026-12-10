package com.biblioteca.presentacion.mapper;

import static com.biblioteca.presentacion.mapper.MapperUtils.lista;
import static com.biblioteca.presentacion.mapper.MapperUtils.siExiste;

import java.util.List;

import com.biblioteca.persistencia.entity.Sancion;
import com.biblioteca.presentacion.dto.response.SancionResponse;
import com.biblioteca.presentacion.dto.response.SancionResumenResponse;

public final class SancionMapper {

    private SancionMapper() {
    }

    public static SancionResponse toResponse(Sancion sancion) {
        return siExiste(sancion, s -> new SancionResponse(
                s.getId(),
                DanioMapper.toResumen(s.getDanio()),
                s.getFechaSancion(), s.isCumplida()));
    }

    public static List<SancionResponse> toResponseList(List<Sancion> sanciones) {
        return lista(sanciones, SancionMapper::toResponse);
    }

    /** Sanción sin su daño, para anidarla dentro del daño. */
    static SancionResumenResponse toResumen(Sancion sancion) {
        return siExiste(sancion, s -> new SancionResumenResponse(s.getId(), s.getFechaSancion(), s.isCumplida()));
    }
}
