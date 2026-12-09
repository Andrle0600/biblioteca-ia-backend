package com.biblioteca.negocio.service;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.biblioteca.persistencia.entity.Ejemplar;
import com.biblioteca.persistencia.entity.EstadoEjemplar;
import com.biblioteca.persistencia.entity.EstadoReservaLibro;
import com.biblioteca.persistencia.entity.Libro;
import com.biblioteca.persistencia.entity.Ubicacion;
import com.biblioteca.persistencia.repository.EjemplarRepository;
import com.biblioteca.persistencia.repository.LibroRepository;
import com.biblioteca.persistencia.repository.ReservaLibroRepository;
import com.biblioteca.persistencia.repository.UbicacionRepository;

@Service
public class EjemplarService {

    private static final List<EstadoReservaLibro> ESTADOS_ACTIVOS = List.of(
            EstadoReservaLibro.PENDIENTE,
            EstadoReservaLibro.ENTREGADO,
            EstadoReservaLibro.CON_RETRASO
    );

    @Autowired
    private EjemplarRepository ejemplarRepository;

    @Autowired
    private LibroRepository libroRepository;

    @Autowired
    private UbicacionRepository ubicacionRepository;

    @Autowired
    private ReservaLibroRepository reservaRepository;

    @Autowired
    private SancionService sancionService;

    public List<Ejemplar> listarEjemplares() {
        return ejemplarRepository.findAll();
    }

    @Transactional
    public Ejemplar guardarEjemplar(Ejemplar ejemplar) {
        if (ejemplar.getId() != null) {
            return actualizarEjemplar(ejemplar);
        }

        if (ejemplar.getCodigoEjemplar() == null || ejemplar.getCodigoEjemplar().isBlank()) {
            throw new IllegalArgumentException("El código del ejemplar es obligatorio");
        }
        String codigo = ejemplar.getCodigoEjemplar().trim();
        if (ejemplarRepository.existsByCodigoEjemplar(codigo)) {
            throw new IllegalArgumentException("Ya existe un ejemplar con ese código");
        }
        ejemplar.setCodigoEjemplar(codigo);

        if (ejemplar.getLibro() == null || ejemplar.getLibro().getId() == null) {
            throw new IllegalArgumentException("El libro del ejemplar es obligatorio");
        }
        Libro libro = libroRepository.findById(ejemplar.getLibro().getId())
                .orElseThrow(() -> new IllegalArgumentException("Libro no encontrado"));
        ejemplar.setLibro(libro);

        if (ejemplar.getUbicacion() == null || ejemplar.getUbicacion().getId() == null) {
            throw new IllegalArgumentException("La ubicación del ejemplar es obligatoria");
        }
        Ubicacion ubicacion = ubicacionRepository.findById(ejemplar.getUbicacion().getId())
                .orElseThrow(() -> new IllegalArgumentException("Ubicación no encontrada"));
        ejemplar.setUbicacion(ubicacion);

        EstadoEjemplar estadoInicial = ejemplar.getEstado() == null
                ? EstadoEjemplar.DISPONIBLE
                : ejemplar.getEstado();
        if (estadoInicial != EstadoEjemplar.DISPONIBLE && estadoInicial != EstadoEjemplar.EN_REPARACION) {
            throw new IllegalStateException("Un ejemplar nuevo solo puede registrarse como DISPONIBLE o EN_REPARACION");
        }
        ejemplar.setEstado(estadoInicial);

        return ejemplarRepository.save(ejemplar);
    }

    public Optional<Ejemplar> buscarEjemplarporId(Long id) {
        return ejemplarRepository.findById(id);
    }

    public Optional<Ejemplar> buscarPorCodigo(String codigo) {
        return ejemplarRepository.findByCodigoEjemplar(codigo);
    }

    public List<Ejemplar> listarPorLibroId(Long libroId) {
        return ejemplarRepository.findByLibroIdOrderByIdAsc(libroId);
    }

    @Transactional
    public Ejemplar actualizarEjemplar(Ejemplar ejemplarActualizado) {
        Ejemplar ejemplarExistente = ejemplarRepository.findById(ejemplarActualizado.getId())
                .orElseThrow(() -> new IllegalArgumentException("Ejemplar no encontrado"));

        if (ejemplarActualizado.getCodigoEjemplar() == null || ejemplarActualizado.getCodigoEjemplar().isBlank()) {
            throw new IllegalArgumentException("El código del ejemplar es obligatorio");
        }
        String nuevoCodigo = ejemplarActualizado.getCodigoEjemplar().trim();
        if (!nuevoCodigo.equals(ejemplarExistente.getCodigoEjemplar())
                && ejemplarRepository.existsByCodigoEjemplar(nuevoCodigo)) {
            throw new IllegalArgumentException("Ya existe otro ejemplar con ese código");
        }
        ejemplarExistente.setCodigoEjemplar(nuevoCodigo);

        EstadoEjemplar estadoActual = ejemplarExistente.getEstado();
        EstadoEjemplar estadoSolicitado = ejemplarActualizado.getEstado();
        if (estadoSolicitado != null && estadoSolicitado != estadoActual) {
            if (estadoActual == EstadoEjemplar.RESERVADO || estadoActual == EstadoEjemplar.PRESTADO) {
                throw new IllegalStateException("No se puede cambiar manualmente el estado de un ejemplar RESERVADO o PRESTADO");
            }
            if (estadoSolicitado != EstadoEjemplar.DISPONIBLE && estadoSolicitado != EstadoEjemplar.EN_REPARACION) {
                throw new IllegalStateException("El cambio manual de estado solo permite DISPONIBLE o EN_REPARACION");
            }
            ejemplarExistente.setEstado(estadoSolicitado);
        }

        if (ejemplarActualizado.getUbicacion() != null && ejemplarActualizado.getUbicacion().getId() != null) {
            Ubicacion ubicacion = ubicacionRepository.findById(ejemplarActualizado.getUbicacion().getId())
                    .orElseThrow(() -> new IllegalArgumentException("Ubicación no encontrada"));
            ejemplarExistente.setUbicacion(ubicacion);
        }

        return ejemplarRepository.save(ejemplarExistente);
    }

    @Transactional
    public void eliminarEjemplar(Long id) {
        if (!ejemplarRepository.existsById(id)) {
            throw new IllegalArgumentException("Ejemplar no encontrado");
        }
        if (reservaRepository.existsByEjemplarIdAndEstadoIn(id, ESTADOS_ACTIVOS)) {
            throw new IllegalStateException("No se puede dar de baja un ejemplar con una reserva o préstamo activo");
        }
        if (sancionService.tieneSancionPendientePorEjemplar(id)) {
            throw new IllegalStateException("No se puede dar de baja un ejemplar con una sanción pendiente asociada");
        }
        ejemplarRepository.deleteById(id);
    }

    public List<EstadoEjemplar> getEstados() {
        return Arrays.asList(EstadoEjemplar.values());
    }

    public List<Ejemplar> listarEjemplaresDisponibles() {
        return ejemplarRepository.findByEstado(EstadoEjemplar.DISPONIBLE);
    }

    /**
     * @deprecated Usar listarEjemplaresDisponibles() sin parámetros; se mantiene temporalmente para EjemplarApiController.
     */
    @Deprecated
    public List<Ejemplar> listarEjemplaresDisponibles(List<Ejemplar> ejemplares) {
        return listarEjemplaresDisponibles();
    }

    public List<Ejemplar> listarEjemplaresDisponibles(Libro libro) {
        return ejemplarRepository.findByLibroAndEstado(libro, EstadoEjemplar.DISPONIBLE);
    }

    public boolean hayEjemplarDisponiblePorLibro(Libro libro) {
        return ejemplarRepository.existsByLibroAndEstado(libro, EstadoEjemplar.DISPONIBLE);
    }
}
