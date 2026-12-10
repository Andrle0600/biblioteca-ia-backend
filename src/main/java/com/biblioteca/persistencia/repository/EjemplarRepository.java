package com.biblioteca.persistencia.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.biblioteca.persistencia.entity.Ejemplar;
import com.biblioteca.persistencia.entity.EstadoEjemplar;
import com.biblioteca.persistencia.entity.Libro;
import com.biblioteca.persistencia.proyeccion.ReporteEjemplarDto;

public interface EjemplarRepository extends JpaRepository<Ejemplar, Long> {

    List<Ejemplar> findByLibro(Libro libro);

    List<Ejemplar> findByEstado(EstadoEjemplar estado);

    List<Ejemplar> findByLibroAndEstado(Libro libro, EstadoEjemplar estado);

    boolean existsByLibroAndEstado(Libro libro, EstadoEjemplar estado);

    Optional<Ejemplar> findByCodigoEjemplar(String codigoEjemplar);

    boolean existsByCodigoEjemplar(String codigoEjemplar);

    List<Ejemplar> findByLibroIdOrderByIdAsc(Long libroId);

    @Query("""
    SELECT new com.biblioteca.persistencia.proyeccion.ReporteEjemplarDto(
        e.codigoEjemplar,
        l.titulo,
        e.estado,
        u.estante,
        u.posicion,
        COUNT(DISTINCT CASE WHEN r.fechaEntrega IS NOT NULL THEN r.id END),
        COUNT(DISTINCT da.id)
    )
    FROM Ejemplar e
    JOIN e.libro l
    JOIN e.ubicacion u
    LEFT JOIN e.reservas r
    LEFT JOIN r.devolucion dv
    LEFT JOIN dv.danio da
    GROUP BY e.id, e.codigoEjemplar, l.titulo, e.estado, u.estante, u.posicion
    ORDER BY e.id ASC
    """)
    List<ReporteEjemplarDto> obtenerDatosReporteEjemplares();
}
