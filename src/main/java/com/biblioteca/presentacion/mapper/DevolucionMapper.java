package com.biblioteca.presentacion.mapper;

import static com.biblioteca.presentacion.mapper.MapperUtils.lista;
import static com.biblioteca.presentacion.mapper.MapperUtils.siExiste;

import java.util.List;

import com.biblioteca.persistencia.entity.Devolucion;
import com.biblioteca.presentacion.dto.response.DevolucionEnReservaResponse;
import com.biblioteca.presentacion.dto.response.DevolucionResponse;
import com.biblioteca.presentacion.dto.response.DevolucionResumenResponse;

public final class DevolucionMapper {

    private DevolucionMapper() {
    }

    public static DevolucionResponse toResponse(Devolucion devolucion) {
        return siExiste(devolucion, d -> new DevolucionResponse(
                d.getId(),
                ReservaMapper.toResumen(d.getReserva()),
                d.getFechaDevolucion(), d.getConforme(),
                DanioMapper.toEnDevolucion(d.getDanio())));
    }

    public static List<DevolucionResponse> toResponseList(List<Devolucion> devoluciones) {
        return lista(devoluciones, DevolucionMapper::toResponse);
    }

    /** Devolución sin su daño, para anidarla dentro de un daño. */
    static DevolucionResumenResponse toResumen(Devolucion devolucion) {
        return siExiste(devolucion, d -> new DevolucionResumenResponse(
                d.getId(),
                ReservaMapper.toResumen(d.getReserva()),
                d.getFechaDevolucion(), d.getConforme()));
    }

    /** Devolución sin su reserva, para anidarla dentro de la reserva. */
    static DevolucionEnReservaResponse toEnReserva(Devolucion devolucion) {
        return siExiste(devolucion, d -> new DevolucionEnReservaResponse(
                d.getId(), d.getFechaDevolucion(), d.getConforme(),
                DanioMapper.toEnDevolucion(d.getDanio())));
    }
}
