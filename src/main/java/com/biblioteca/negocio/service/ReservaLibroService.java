package com.biblioteca.negocio.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import lombok.RequiredArgsConstructor;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.biblioteca.negocio.evento.ReservasDeUsuarioCambiadasEvent;
import com.biblioteca.negocio.exception.RecursoNoEncontradoException;
import com.biblioteca.persistencia.entity.Ejemplar;
import com.biblioteca.persistencia.entity.EstadoEjemplar;
import com.biblioteca.persistencia.entity.EstadoReservaLibro;
import com.biblioteca.persistencia.entity.Reserva;
import com.biblioteca.persistencia.entity.User;
import com.biblioteca.persistencia.repository.EjemplarRepository;
import com.biblioteca.persistencia.repository.ReservaLibroRepository;
import com.biblioteca.persistencia.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class ReservaLibroService {

    private static final long PLAZO_PRESTAMO_DIAS = 14L;
    private static final List<EstadoReservaLibro> ESTADOS_ACTIVOS = List.of(
            EstadoReservaLibro.PENDIENTE,
            EstadoReservaLibro.ENTREGADO,
            EstadoReservaLibro.CON_RETRASO
    );
    private static final List<EstadoReservaLibro> ESTADOS_ENTREGADOS = List.of(
            EstadoReservaLibro.ENTREGADO,
            EstadoReservaLibro.CON_RETRASO
    );

    private final ReservaLibroRepository reservaRepository;

    private final DevolucionService devolucionService;

    private final UserRepository userRepository;

    private final EjemplarRepository ejemplarRepository;

    private final SancionService sancionService;

    private final ApplicationEventPublisher eventos;

    public List<Reserva> listarReservas() {
        return reservaRepository.findAll();
    }

    public Optional<Reserva> buscarPorId(Long id) {
        return reservaRepository.findById(id);
    }

    public List<Reserva> listarReservasPorUsuario(Long usuarioId) {
        return reservaRepository.findByUserIdOrderByFechaReservaDesc(usuarioId);
    }

    @Transactional
    public Reserva crearReserva(Long usuarioId, Long ejemplarId, LocalDate fechaRecojo) {
        if (fechaRecojo == null) {
            throw new IllegalArgumentException("La fecha de recojo es obligatoria");
        }
        if (fechaRecojo.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de recojo no puede ser anterior a hoy");
        }

        User usuario = userRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (!usuario.isEnabled()) {
            throw new IllegalStateException("El usuario no está habilitado para solicitar reservas");
        }
        if (sancionService.tieneSancionPendiente(usuarioId)) {
            throw new IllegalStateException("El usuario tiene una sanción pendiente");
        }
        if (reservaRepository.existsByUserIdAndEstadoIn(usuarioId, ESTADOS_ACTIVOS)) {
            throw new IllegalStateException("El usuario ya tiene una reserva o préstamo activo");
        }

        Ejemplar ejemplar = ejemplarRepository.findById(ejemplarId)
                .orElseThrow(() -> new IllegalArgumentException("Ejemplar no encontrado"));

        if (ejemplar.getEstado() != EstadoEjemplar.DISPONIBLE
                || reservaRepository.existsByEjemplarIdAndEstadoIn(ejemplarId, ESTADOS_ACTIVOS)) {
            throw new IllegalStateException("El ejemplar no está disponible para reservar");
        }

        ejemplar.setEstado(EstadoEjemplar.RESERVADO);
        ejemplarRepository.save(ejemplar);

        Reserva reserva = new Reserva();
        reserva.setUser(usuario);
        reserva.setEjemplar(ejemplar);
        reserva.setFechaReserva(fechaRecojo.atStartOfDay());
        reserva.setFechaEntrega(null);
        reserva.setEstado(EstadoReservaLibro.PENDIENTE);

        Reserva guardada = reservaRepository.save(reserva);

        // El perfil vectorial se recalcula después de confirmar la reserva (ver ActualizacionPerfilListener)
        eventos.publishEvent(new ReservasDeUsuarioCambiadasEvent(usuario.getId()));

        return guardada;
    }

    public List<Reserva> listarReservasPendientes() {
        return reservaRepository.findByEstado(EstadoReservaLibro.PENDIENTE);
    }

    public List<Reserva> buscarReservasPendientesPorLector(String termino) {
        if (termino == null || termino.isBlank()) {
            return listarReservasPendientes();
        }
        return reservaRepository.buscarPendientesPorLector(termino.trim());
    }

    public List<Reserva> listarReservasEntregadas() {
        return reservaRepository.findByEstadoIn(ESTADOS_ENTREGADOS);
    }

    public List<Reserva> listarReservasRetrasadas() {
        LocalDateTime fechaLimite = LocalDateTime.now().minusDays(PLAZO_PRESTAMO_DIAS);
        return reservaRepository.buscarReservasRetrasadas(
            fechaLimite,
            EstadoReservaLibro.ENTREGADO
        );
    }

    @Transactional
    public Reserva entregarReserva(Long reservaId) {
        Reserva reserva = reservaRepository.findById(reservaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Reserva no encontrada"));

        if (reserva.getEstado() != EstadoReservaLibro.PENDIENTE) {
            throw new IllegalStateException("Solo se puede entregar una reserva en estado PENDIENTE");
        }

        User usuario = reserva.getUser();
        if (usuario == null || !usuario.isEnabled()) {
            throw new IllegalStateException("El usuario no está habilitado para recibir el ejemplar");
        }
        if (sancionService.tieneSancionPendiente(usuario.getId())) {
            throw new IllegalStateException("El usuario tiene una sanción pendiente");
        }

        Ejemplar ejemplar = reserva.getEjemplar();
        if (ejemplar == null || ejemplar.getEstado() != EstadoEjemplar.RESERVADO) {
            throw new IllegalStateException("El ejemplar no se encuentra en estado RESERVADO");
        }

        reserva.setEstado(EstadoReservaLibro.ENTREGADO);
        reserva.setFechaEntrega(LocalDateTime.now());

        ejemplar.setEstado(EstadoEjemplar.PRESTADO);
        ejemplarRepository.save(ejemplar);

        Reserva guardada = reservaRepository.save(reserva);
        devolucionService.abrirParaReserva(guardada);

        return guardada;
    }

    @Transactional
    public Reserva cancelarReserva(Long reservaId) {
        Reserva reserva = reservaRepository.findById(reservaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Reserva no encontrada"));

        if (reserva.getEstado() != EstadoReservaLibro.PENDIENTE) {
            throw new IllegalStateException("Solo se puede cancelar una reserva en estado PENDIENTE");
        }
        if (reserva.getDevolucion() != null || devolucionService.buscarPorReservaId(reservaId).isPresent()) {
            throw new IllegalStateException("Una reserva con devolución asociada no puede cancelarse");
        }

        reserva.setEstado(EstadoReservaLibro.CANCELADO);

        Ejemplar ejemplar = reserva.getEjemplar();
        if (ejemplar != null) {
            ejemplar.setEstado(EstadoEjemplar.DISPONIBLE);
            ejemplarRepository.save(ejemplar);
        }

        return reservaRepository.save(reserva);
    }

    @Transactional
    public void cancelarReservasPendientesDeUsuario(Long usuarioId) {
        List<Reserva> pendientes = reservaRepository.findByUserIdAndEstado(usuarioId, EstadoReservaLibro.PENDIENTE);
        for (Reserva reserva : pendientes) {
            cancelarReserva(reserva.getId());
        }
    }

    public List<Reserva> listarReservasRecientes() {
        return reservaRepository.findTop10ByOrderByFechaReservaDesc();
    }

    public Optional<Reserva> pendientesPorCodigo(String codigo) {
        return reservaRepository.findByEjemplarCodigoEjemplarAndEstadoIn(codigo, ESTADOS_ENTREGADOS);
    }

    /*public Reserva devolverReserva(Reserva reservaActualizada) {
        reservaActualizada.setEstado(EstadoReservaLibro.DEVUELTO);
        // Registrar la fecha real de devolución para que la reserva
        // no siga apareciendo como pendiente (fechaRealDevolucion IS NULL)
        reservaActualizada.setFechaRealDevolucion(LocalDateTime.now());
        Ejemplar ejemplarReserva=reservaActualizada.getEjemplar();
        ejemplarReserva.setEstado(EstadoEjemplar.DISPONIBLE);
        ejemplarRepository.save(ejemplarReserva);
        Reserva devuelta = reservaRepository.save(reservaActualizada);

        // Recalcular el perfil vectorial del usuario tras la devolución.
        // Si falla, no debe romper la devolución.
        try {
            if (reservaActualizada.getUser() != null) {
                perfilVectorService.actualizarPerfil(reservaActualizada.getUser());
            }
        } catch (Exception e) {
            // El perfil vectorial es opcional para el flujo de devoluciones
        }

        return devuelta;
    }*/
}
