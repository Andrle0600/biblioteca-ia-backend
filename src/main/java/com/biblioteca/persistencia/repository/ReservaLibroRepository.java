
package com.biblioteca.persistencia.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.biblioteca.persistencia.entity.EstadoReservaLibro;
import com.biblioteca.persistencia.entity.Reserva;
import com.biblioteca.persistencia.entity.User;
import com.biblioteca.persistencia.proyeccion.ReportePrestamoDto;

public interface ReservaLibroRepository extends JpaRepository<Reserva, Long> {

    List<Reserva> findByEstado(EstadoReservaLibro estado);

    List<Reserva> findByEstadoIn(Collection<EstadoReservaLibro> estados);

    List<Reserva> findByUser(User user);

    List<Reserva> findByUserIdOrderByFechaReservaDesc(Long userId);

    List<Reserva> findByUserIdAndEstado(Long userId, EstadoReservaLibro estado);

    List<Reserva> findTop10ByOrderByFechaReservaDesc();

    @Query("""
    SELECT r FROM Reserva r
    JOIN r.devolucion d
    WHERE r.fechaEntrega < :fechaLimite
    AND d.fechaDevolucion IS NULL
    AND r.estado = :estado
    """)
    List<Reserva> buscarReservasRetrasadas(
        @Param("fechaLimite") LocalDateTime fechaLimite,
        @Param("estado") EstadoReservaLibro estado
    );

    @Query("""
    SELECT r FROM Reserva r
    JOIN r.user u
    WHERE r.estado = com.biblioteca.persistencia.entity.EstadoReservaLibro.PENDIENTE
      AND (
        LOWER(u.nombres) LIKE LOWER(CONCAT('%', :q, '%'))
        OR LOWER(u.apellidos) LIKE LOWER(CONCAT('%', :q, '%'))
        OR u.dni LIKE CONCAT('%', :q, '%')
      )
    """)
    List<Reserva> buscarPendientesPorLector(@Param("q") String q);

    boolean existsByUserIdAndEstadoIn(Long userId, Collection<EstadoReservaLibro> estados);

    boolean existsByEjemplarIdAndEstadoIn(Long ejemplarId, Collection<EstadoReservaLibro> estados);

    boolean existsByEjemplarLibroIdAndEstadoIn(Long libroId, Collection<EstadoReservaLibro> estados);

    /**
     * @deprecated Excluye reservas PENDIENTE que aún no tienen Devolucion; migrar en ReservaLibroService a findByEstado / findByEstadoIn.
     */
    @Deprecated
    List<Reserva> findByDevolucionFechaDevolucionIsNull();

    Optional<Reserva> findByEjemplarCodigoEjemplarAndEstadoIn(
        String codigo,
        List<EstadoReservaLibro> estados
    );

    @Query("""
    SELECT new com.biblioteca.persistencia.proyeccion.ReportePrestamoDto(
        u.nombres,
        u.apellidos,
        l.titulo,
        r.estado,
        r.fechaReserva,
        r.fechaEntrega,
        d.fechaDevolucion
    )
    FROM Reserva r
    JOIN r.user u
    JOIN r.ejemplar e
    JOIN e.libro l
    LEFT JOIN r.devolucion d
    WHERE r.estado <> com.biblioteca.persistencia.entity.EstadoReservaLibro.PENDIENTE
    ORDER BY r.id ASC
    """)
    List<ReportePrestamoDto> obtenerDatosReportePrestamos();

    @Query("""
    SELECT new com.biblioteca.persistencia.proyeccion.ReportePrestamoDto(
        u.nombres,
        u.apellidos,
        l.titulo,
        r.estado,
        r.fechaReserva,
        r.fechaEntrega,
        d.fechaDevolucion
    )
    FROM Reserva r
    JOIN r.user u
    JOIN r.ejemplar e
    JOIN e.libro l
    LEFT JOIN r.devolucion d
    WHERE r.estado <> com.biblioteca.persistencia.entity.EstadoReservaLibro.PENDIENTE
      AND r.fechaReserva >= :desde
      AND r.fechaReserva < :hastaExclusiva
    ORDER BY r.id ASC
    """)
    List<ReportePrestamoDto> obtenerDatosReportePrestamosPorRango(
        @Param("desde") LocalDateTime desde,
        @Param("hastaExclusiva") LocalDateTime hastaExclusiva
    );
}
