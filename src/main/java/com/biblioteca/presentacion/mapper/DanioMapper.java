package com.biblioteca.presentacion.mapper;

import static com.biblioteca.presentacion.mapper.MapperUtils.lista;
import static com.biblioteca.presentacion.mapper.MapperUtils.siExiste;

import java.util.List;

import com.biblioteca.persistencia.entity.Danio;
import com.biblioteca.presentacion.dto.response.DanioEnDevolucionResponse;
import com.biblioteca.presentacion.dto.response.DanioResponse;
import com.biblioteca.presentacion.dto.response.DanioResumenResponse;

public final class DanioMapper {

    private DanioMapper() {
    }

    public static DanioResponse toResponse(Danio danio) {
        return siExiste(danio, d -> new DanioResponse(
                d.getId(),
                DevolucionMapper.toResumen(d.getDevolucion()),
                d.getDescripcion(), d.isGrave(),
                SancionMapper.toResumen(d.getSancion())));
    }

    public static List<DanioResponse> toResponseList(List<Danio> danios) {
        return lista(danios, DanioMapper::toResponse);
    }

    /** Daño sin su sanción, para anidarlo dentro de una sanción. */
    static DanioResumenResponse toResumen(Danio danio) {
        return siExiste(danio, d -> new DanioResumenResponse(
                d.getId(),
                DevolucionMapper.toResumen(d.getDevolucion()),
                d.getDescripcion(), d.isGrave()));
    }

    /** Daño sin su devolución, para anidarlo dentro de la devolución. */
    static DanioEnDevolucionResponse toEnDevolucion(Danio danio) {
        return siExiste(danio, d -> new DanioEnDevolucionResponse(
                d.getId(), d.getDescripcion(), d.isGrave(),
                SancionMapper.toResumen(d.getSancion())));
    }
}
