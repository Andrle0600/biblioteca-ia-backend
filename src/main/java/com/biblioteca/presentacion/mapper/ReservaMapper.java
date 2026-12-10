package com.biblioteca.presentacion.mapper;

import static com.biblioteca.presentacion.mapper.MapperUtils.lista;
import static com.biblioteca.presentacion.mapper.MapperUtils.siExiste;

import java.util.List;

import com.biblioteca.persistencia.entity.Reserva;
import com.biblioteca.presentacion.dto.response.ReservaDeUsuarioResponse;
import com.biblioteca.presentacion.dto.response.ReservaResponse;
import com.biblioteca.presentacion.dto.response.ReservaResumenResponse;

public final class ReservaMapper {

    private ReservaMapper() {
    }

    public static ReservaResponse toResponse(Reserva reserva) {
        return siExiste(reserva, r -> new ReservaResponse(
                r.getId(),
                UsuarioMapper.toResumen(r.getUser()),
                EjemplarMapper.toResponse(r.getEjemplar()),
                r.getFechaReserva(), r.getFechaEntrega(), r.getEstado(),
                DevolucionMapper.toEnReserva(r.getDevolucion())));
    }

    public static List<ReservaResponse> toResponseList(List<Reserva> reservas) {
        return lista(reservas, ReservaMapper::toResponse);
    }

    /** Reserva sin su devolución, para anidarla dentro de una devolución. */
    static ReservaResumenResponse toResumen(Reserva reserva) {
        return siExiste(reserva, r -> new ReservaResumenResponse(
                r.getId(),
                UsuarioMapper.toResumen(r.getUser()),
                EjemplarMapper.toResponse(r.getEjemplar()),
                r.getFechaReserva(), r.getFechaEntrega(), r.getEstado()));
    }

    /** Reserva sin usuario ni ejemplar, para listarla dentro de su usuario. */
    static ReservaDeUsuarioResponse toDeUsuario(Reserva reserva) {
        return new ReservaDeUsuarioResponse(
                reserva.getId(), reserva.getFechaReserva(), reserva.getFechaEntrega(), reserva.getEstado(),
                DevolucionMapper.toEnReserva(reserva.getDevolucion()));
    }
}
