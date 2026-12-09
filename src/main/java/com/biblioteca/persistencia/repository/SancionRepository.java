package com.biblioteca.persistencia.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.biblioteca.persistencia.entity.Sancion;

@Repository
public interface SancionRepository extends JpaRepository<Sancion, Long> {

    @Query("""
        SELECT (COUNT(s) > 0) FROM Sancion s
        JOIN s.danio d
        JOIN d.devolucion dv
        JOIN dv.reserva r
        WHERE r.user.id = :userId AND s.cumplida = false
    """)
    boolean existeSancionPendientePorUsuario(@Param("userId") Long userId);

    @Query("""
        SELECT s FROM Sancion s
        JOIN s.danio d
        JOIN d.devolucion dv
        JOIN dv.reserva r
        WHERE r.user.id = :userId AND s.cumplida = false
    """)
    List<Sancion> listarSancionesPendientesPorUsuario(@Param("userId") Long userId);

    List<Sancion> findByCumplidaFalse();

    Optional<Sancion> findByDanioId(Long danioId);

    @Query("""
        SELECT (COUNT(s) > 0) FROM Sancion s
        JOIN s.danio d
        JOIN d.devolucion dv
        JOIN dv.reserva r
        WHERE r.ejemplar.id = :ejemplarId AND s.cumplida = false
    """)
    boolean existeSancionPendientePorEjemplar(@Param("ejemplarId") Long ejemplarId);

    @Query("""
        SELECT (COUNT(s) > 0) FROM Sancion s
        JOIN s.danio d
        JOIN d.devolucion dv
        JOIN dv.reserva r
        WHERE r.ejemplar.libro.id = :libroId AND s.cumplida = false
    """)
    boolean existeSancionPendientePorLibro(@Param("libroId") Long libroId);
}
