package com.biblioteca.negocio.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.biblioteca.persistencia.entity.Devolucion;
import com.biblioteca.persistencia.entity.Ejemplar;
import com.biblioteca.persistencia.entity.EstadoEjemplar;
import com.biblioteca.persistencia.entity.EstadoReservaLibro;
import com.biblioteca.persistencia.entity.Reserva;
import com.biblioteca.persistencia.entity.User;
import com.biblioteca.persistencia.repository.DevolucionRepository;
import com.biblioteca.persistencia.repository.EjemplarRepository;
import com.biblioteca.persistencia.repository.ReservaLibroRepository;
import com.biblioteca.persistencia.repository.UserRepository;

@Service
public class ReservaLibroService {

    private static final long PLAZO_PRESTAMO_DIAS = 7L;

    @Autowired
    private ReservaLibroRepository reservaRepository;

    @Autowired
    private DevolucionRepository devolucionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EjemplarRepository ejemplarRepository;

    @Autowired
    private PerfilVectorService perfilVectorService;

    public List<Reserva> listarReservas() {
        return reservaRepository.findAll();
    }

    public Reserva guardarReserva(Reserva reserva) {
        return reservaRepository.save(reserva);
    }

    public Reserva crearReserva(Long usuarioId, Long ejemplarId, LocalDate fechaRecojo) {
    User usuario = userRepository.findById(usuarioId).orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
    Ejemplar ejemplar = ejemplarRepository.findById(ejemplarId).orElseThrow(() -> new RuntimeException("Ejemplar no encontrado"));

    ejemplar.setEstado(EstadoEjemplar.RESERVADO);
    ejemplarRepository.save(ejemplar);

    Reserva reserva = new Reserva();
    reserva.setUser(usuario);
    reserva.setEjemplar(ejemplar);
    LocalDateTime fechaInicio = fechaRecojo.atStartOfDay();
    reserva.setFechaReserva(fechaInicio);
    reserva.setEstado(EstadoReservaLibro.PENDIENTE);

    Reserva guardada = reservaRepository.save(reserva);

    // Actualizar el perfil vectorial del usuario con el libro recién reservado.
    // Si falla (p. ej. el libro aún no tiene embedding), no debe romper la reserva.
    try {
        perfilVectorService.actualizarPerfil(usuario);
    } catch (Exception e) {
        // El perfil vectorial es opcional para el flujo de reservas
    }

    return guardada;
}

    public List<Reserva> listarReservasPendientes() {
        return reservaRepository.findByDevolucionFechaDevolucionIsNull();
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
                .orElseThrow(() -> new RuntimeException("Reserva no encontrada"));

        if (reserva.getEstado() != EstadoReservaLibro.PENDIENTE) {
            throw new IllegalStateException("Solo se puede entregar una reserva en estado PENDIENTE");
        }
        if (reserva.getDevolucion() != null || devolucionRepository.findByReservaId(reservaId).isPresent()) {
            throw new IllegalStateException("La reserva ya tiene una devolución asociada");
        }

        reserva.setEstado(EstadoReservaLibro.ENTREGADO);
        reserva.setFechaEntrega(LocalDateTime.now());

        Ejemplar ejemplar = reserva.getEjemplar();
        if (ejemplar != null) {
            ejemplar.setEstado(EstadoEjemplar.PRESTADO);
            ejemplarRepository.save(ejemplar);
        }

        Devolucion devolucion = new Devolucion();
        devolucion.setReserva(reserva);
        devolucion.setFechaDevolucion(null);
        devolucion.setConforme(null);
        reserva.setDevolucion(devolucion);

        return reservaRepository.save(reserva);
    }

    @Transactional
    public Reserva cancelarReserva(Long reservaId) {
        Reserva reserva = reservaRepository.findById(reservaId)
                .orElseThrow(() -> new RuntimeException("Reserva no encontrada"));

        if (reserva.getEstado() != EstadoReservaLibro.PENDIENTE) {
            throw new IllegalStateException("Solo se puede cancelar una reserva en estado PENDIENTE");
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
    public Devolucion registrarDevolucion(Long reservaId, boolean conforme) {
        Reserva reserva = reservaRepository.findById(reservaId)
                .orElseThrow(() -> new RuntimeException("Reserva no encontrada"));

        if (reserva.getEstado() != EstadoReservaLibro.ENTREGADO) {
            throw new IllegalStateException("Solo se puede devolver una reserva en estado ENTREGADO");
        }

        Devolucion devolucion = devolucionRepository.findByReservaId(reservaId)
                .orElseThrow(() -> new IllegalStateException("La reserva entregada no tiene fila de devolución"));

        if (devolucion.getFechaDevolucion() != null) {
            throw new IllegalStateException("La devolución ya fue registrada");
        }

        devolucion.setFechaDevolucion(LocalDateTime.now());
        devolucion.setConforme(conforme);

        // Cuando conforme == false, aquí se registrará la fila correspondiente en Danio en esta misma transacción.
        reserva.setEstado(EstadoReservaLibro.DEVUELTO);

        Ejemplar ejemplar = reserva.getEjemplar();
        if (ejemplar != null) {
            ejemplar.setEstado(conforme ? EstadoEjemplar.DISPONIBLE : EstadoEjemplar.EN_REPARACION);
            ejemplarRepository.save(ejemplar);
        }

        reservaRepository.save(reserva);
        Devolucion guardada = devolucionRepository.save(devolucion);

        try {
            if (reserva.getUser() != null) {
                perfilVectorService.actualizarPerfil(reserva.getUser());
            }
        } catch (Exception e) {
            // El perfil vectorial es opcional para el flujo de devoluciones
        }

        return guardada;
    }

    public List<Reserva> listarReservasRecientes() {
        return reservaRepository.findTop10ByOrderByFechaReservaDesc();
    }

    public Optional<Reserva> pendientesPorCodigo(String codigo){
        return reservaRepository.findByEjemplarCodigoEjemplarAndEstadoIn(codigo, List.of(EstadoReservaLibro.PENDIENTE, EstadoReservaLibro.CON_RETRASO));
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
