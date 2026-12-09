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
}
