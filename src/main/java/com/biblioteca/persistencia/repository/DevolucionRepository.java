package com.biblioteca.persistencia.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.biblioteca.persistencia.entity.Devolucion;
import com.biblioteca.persistencia.entity.EstadoReservaLibro;
import com.biblioteca.persistencia.proyeccion.ReporteDevolucionDto;

public interface DevolucionRepository extends JpaRepository<Devolucion, Long> {

    Optional<Devolucion> findByReservaId(Long reservaId);

    List<Devolucion> findByFechaDevolucionIsNull();

    @Query("""
        SELECT d FROM Devolucion d
        JOIN d.reserva r
        WHERE d.fechaDevolucion IS NULL
          AND r.fechaEntrega < :fechaLimite
          AND r.estado IN :estados
    """)
    List<Devolucion> buscarDevolucionesAtrasadas(
        @Param("fechaLimite") LocalDateTime fechaLimite,
        @Param("estados") Collection<EstadoReservaLibro> estados
    );

    @Query("""
    SELECT new com.biblioteca.persistencia.proyeccion.ReporteDevolucionDto(
        u.nombres,
        u.apellidos,
        u.telefono,
        u.username,
        l.titulo,
        e.codigoEjemplar,
        e.estado,
        r.fechaEntrega,
        d.fechaDevolucion,
        d.conforme,
        da.grave,
        s.cumplida,
        s.fechaSancion
    )
    FROM Devolucion d
    JOIN d.reserva r
    JOIN r.user u
    JOIN r.ejemplar e
    JOIN e.libro l
    LEFT JOIN d.danio da
    LEFT JOIN da.sancion s
    WHERE d.fechaDevolucion IS NOT NULL
    ORDER BY d.id ASC
    """)
    List<ReporteDevolucionDto> obtenerDatosReporteDevoluciones();

    @Query("""
    SELECT new com.biblioteca.persistencia.proyeccion.ReporteDevolucionDto(
        u.nombres,
        u.apellidos,
        u.telefono,
        u.username,
        l.titulo,
        e.codigoEjemplar,
        e.estado,
        r.fechaEntrega,
        d.fechaDevolucion,
        d.conforme,
        da.grave,
        s.cumplida,
        s.fechaSancion
    )
    FROM Devolucion d
    JOIN d.reserva r
    JOIN r.user u
    JOIN r.ejemplar e
    JOIN e.libro l
    LEFT JOIN d.danio da
    LEFT JOIN da.sancion s
    WHERE d.fechaDevolucion IS NOT NULL
      AND d.fechaDevolucion >= :desde
      AND d.fechaDevolucion < :hastaExclusiva
    ORDER BY d.id ASC
    """)
    List<ReporteDevolucionDto> obtenerDatosReporteDevolucionesPorRango(
        @Param("desde") LocalDateTime desde,
        @Param("hastaExclusiva") LocalDateTime hastaExclusiva
    );
}
