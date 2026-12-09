
package com.biblioteca.persistencia.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.biblioteca.persistencia.entity.EstadoReservaLibro;
import com.biblioteca.persistencia.entity.Reserva;
import com.biblioteca.persistencia.entity.User;

public interface ReservaLibroRepository extends JpaRepository<Reserva, Long> {

    List<Reserva> findByEstado(EstadoReservaLibro estado);

    List<Reserva> findByUser(User user);

    List<Reserva> findTop10ByOrderByFechaReservaDesc();

    @Query("""
    SELECT r FROM Reserva r
    JOIN r.devolucion d
    WHERE r.fecha_entrega < :fechaLimite
    AND d.fechaDevolucion IS NULL
    AND r.estado = :estado
    """)
    List<Reserva> buscarReservasRetrasadas(
        @Param("fechaLimite") LocalDateTime fechaLimite,
        @Param("estado") EstadoReservaLibro estado
    );

    List<Reserva> findByDevolucionFechaDevolucionIsNull();

    Optional<Reserva> findByEjemplarCodigoEjemplarAndEstadoIn(
        String codigo,
        List<EstadoReservaLibro> estados
    );
}
