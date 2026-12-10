package com.biblioteca.negocio.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import lombok.RequiredArgsConstructor;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.biblioteca.negocio.evento.ReservasDeUsuarioCambiadasEvent;
import com.biblioteca.negocio.exception.RecursoNoEncontradoException;
import com.biblioteca.persistencia.entity.Devolucion;
import com.biblioteca.persistencia.entity.Ejemplar;
import com.biblioteca.persistencia.entity.EstadoEjemplar;
import com.biblioteca.persistencia.entity.EstadoReservaLibro;
import com.biblioteca.persistencia.entity.Reserva;
import com.biblioteca.persistencia.repository.DevolucionRepository;
import com.biblioteca.persistencia.repository.EjemplarRepository;
import com.biblioteca.persistencia.repository.ReservaLibroRepository;

@Service
@RequiredArgsConstructor
public class DevolucionService {

    private static final long PLAZO_PRESTAMO_DIAS = 14L;
    private static final List<EstadoReservaLibro> ESTADOS_DEVOLVIBLES = List.of(
            EstadoReservaLibro.ENTREGADO,
            EstadoReservaLibro.CON_RETRASO
    );

    private final DevolucionRepository devolucionRepository;

    private final ReservaLibroRepository reservaRepository;

    private final EjemplarRepository ejemplarRepository;

    private final DanioService danioService;

    private final ApplicationEventPublisher eventos;

    public List<Devolucion> listarTodas() {
        return devolucionRepository.findAll();
    }

    public Optional<Devolucion> buscarPorId(Long id) {
        return devolucionRepository.findById(id);
    }

    public List<Devolucion> listarDevolucionesPendientes() {
        return devolucionRepository.findByFechaDevolucionIsNull();
    }

    public List<Devolucion> listarDevolucionesAtrasadas() {
        LocalDateTime fechaLimite = LocalDateTime.now().minusDays(PLAZO_PRESTAMO_DIAS);
        return devolucionRepository.buscarDevolucionesAtrasadas(fechaLimite, ESTADOS_DEVOLVIBLES);
    }

    public Optional<Devolucion> buscarPorReservaId(Long reservaId) {
        return devolucionRepository.findByReservaId(reservaId);
    }

    public Optional<Devolucion> buscarPendientePorCodigoEjemplar(String codigoEjemplar) {
        return reservaRepository.findByEjemplarCodigoEjemplarAndEstadoIn(codigoEjemplar, ESTADOS_DEVOLVIBLES)
                .flatMap(reserva -> devolucionRepository.findByReservaId(reserva.getId()))
                .filter(devolucion -> devolucion.getFechaDevolucion() == null);
    }

    @Transactional
    public Devolucion abrirParaReserva(Reserva reserva) {
        if (reserva == null || reserva.getId() == null) {
            throw new IllegalArgumentException("La reserva debe existir antes de abrir su devolución");
        }
        if (reserva.getDevolucion() != null || devolucionRepository.findByReservaId(reserva.getId()).isPresent()) {
            throw new IllegalStateException("La reserva ya tiene una devolución asociada");
        }

        Devolucion devolucion = new Devolucion();
        devolucion.setReserva(reserva);
        devolucion.setFechaDevolucion(null);
        devolucion.setConforme(null);

        Devolucion guardada = devolucionRepository.save(devolucion);
        reserva.setDevolucion(guardada);
        return guardada;
    }

    @Transactional
    public Devolucion registrarDevolucionConforme(Long reservaId) {
        Reserva reserva = obtenerReservaDevolvible(reservaId);
        Devolucion devolucion = obtenerDevolucionAbierta(reservaId);

        if (danioService.buscarPorDevolucionId(devolucion.getId()).isPresent()) {
            throw new IllegalStateException("No se puede registrar devolución conforme si ya existe un daño asociado");
        }

        devolucion.setFechaDevolucion(LocalDateTime.now());
        devolucion.setConforme(true);
        reserva.setEstado(EstadoReservaLibro.DEVUELTO);

        Ejemplar ejemplar = reserva.getEjemplar();
        if (ejemplar != null) {
            ejemplar.setEstado(EstadoEjemplar.DISPONIBLE);
            ejemplarRepository.save(ejemplar);
        }

        reservaRepository.save(reserva);
        Devolucion guardada = devolucionRepository.save(devolucion);

        actualizarPerfilVectorialSeguro(reserva);
        return guardada;
    }

    @Transactional
    public Devolucion registrarDevolucionConDanio(Long reservaId, String descripcionDanio, boolean grave) {
        if (descripcionDanio == null || descripcionDanio.isBlank()) {
            throw new IllegalArgumentException("La descripción del daño es obligatoria cuando la devolución no es conforme");
        }

        Reserva reserva = obtenerReservaDevolvible(reservaId);
        Devolucion devolucion = obtenerDevolucionAbierta(reservaId);

        devolucion.setFechaDevolucion(LocalDateTime.now());
        devolucion.setConforme(false);
        reserva.setEstado(EstadoReservaLibro.DEVUELTO);

        Ejemplar ejemplar = reserva.getEjemplar();
        if (ejemplar != null) {
            ejemplar.setEstado(EstadoEjemplar.EN_REPARACION);
            ejemplarRepository.save(ejemplar);
        }

        reservaRepository.save(reserva);
        Devolucion guardada = devolucionRepository.save(devolucion);
        danioService.registrarDanioConSancion(guardada, descripcionDanio, grave);

        actualizarPerfilVectorialSeguro(reserva);
        return guardada;
    }

    private Reserva obtenerReservaDevolvible(Long reservaId) {
        Reserva reserva = reservaRepository.findById(reservaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Reserva no encontrada"));

        if (!ESTADOS_DEVOLVIBLES.contains(reserva.getEstado())) {
            throw new IllegalStateException("Solo se puede devolver una reserva en estado ENTREGADO o CON_RETRASO");
        }
        return reserva;
    }

    private Devolucion obtenerDevolucionAbierta(Long reservaId) {
        Devolucion devolucion = devolucionRepository.findByReservaId(reservaId)
                .orElseThrow(() -> new IllegalStateException("La reserva entregada no tiene fila de devolución"));

        if (devolucion.getFechaDevolucion() != null) {
            throw new IllegalStateException("La devolución ya fue registrada");
        }
        return devolucion;
    }

    /** El perfil vectorial se recalcula después de confirmar la devolución (ver ActualizacionPerfilListener). */
    private void actualizarPerfilVectorialSeguro(Reserva reserva) {
        if (reserva.getUser() != null) {
            eventos.publishEvent(new ReservasDeUsuarioCambiadasEvent(reserva.getUser().getId()));
        }
    }
}
