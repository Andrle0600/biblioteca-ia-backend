package com.biblioteca.presentacion.mapper;

import static com.biblioteca.presentacion.mapper.MapperUtils.lista;
import static com.biblioteca.presentacion.mapper.MapperUtils.siExiste;

import java.util.List;

import com.biblioteca.persistencia.entity.Ubicacion;
import com.biblioteca.presentacion.dto.request.UbicacionRequest;
import com.biblioteca.presentacion.dto.response.UbicacionResponse;
import com.biblioteca.presentacion.dto.response.UbicacionResumenResponse;

public final class UbicacionMapper {

    private UbicacionMapper() {
    }

    public static UbicacionResponse toResponse(Ubicacion ubicacion) {
        return siExiste(ubicacion, u -> new UbicacionResponse(
                u.getId(), u.getEstante(), u.getPosicion(),
                lista(u.getEjemplares(), EjemplarMapper::toEnUbicacion)));
    }

    public static List<UbicacionResponse> toResponseList(List<Ubicacion> ubicaciones) {
        return lista(ubicaciones, UbicacionMapper::toResponse);
    }

    public static UbicacionResumenResponse toResumen(Ubicacion ubicacion) {
        return siExiste(ubicacion, u -> new UbicacionResumenResponse(u.getId(), u.getEstante(), u.getPosicion()));
    }

    public static Ubicacion toEntity(UbicacionRequest request) {
        Ubicacion ubicacion = new Ubicacion();
        ubicacion.setId(request.id());
        ubicacion.setEstante(request.estante());
        ubicacion.setPosicion(request.posicion());
        return ubicacion;
    }
}
