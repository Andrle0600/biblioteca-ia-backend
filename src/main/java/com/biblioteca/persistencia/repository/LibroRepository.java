package com.biblioteca.persistencia.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.biblioteca.persistencia.entity.Libro;
import com.biblioteca.persistencia.proyeccion.ReporteCatalogoLibroDto;

public interface LibroRepository extends JpaRepository<Libro, Long> {

    List<Libro> findByTituloIgnoreCase(String titulo);

    List<Libro> findAllByOrderByTituloAsc();

    List<Libro> findAllByOrderByTituloDesc();

    @Query("SELECT r FROM Libro r WHERE LOWER(r.titulo) LIKE LOWER(CONCAT('%',:nombre,'%'))")
    List<Libro> buscarPorTitulo(@Param("nombre") String nombre);

    Optional<Libro> findBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);

    @Query("SELECT DISTINCT l.editorial FROM Libro l WHERE l.editorial IS NOT NULL")
    List<String> findDistinctEditoriales();

    @Query("SELECT DISTINCT l.genero FROM Libro l WHERE l.genero IS NOT NULL")
    List<String> findDistinctGeneros();

    @Query("""
        SELECT l FROM Libro l
        WHERE (:titulo IS NULL OR :titulo = '' OR LOWER(l.titulo) LIKE LOWER(CONCAT('%', :titulo, '%')))
          AND (:editorial IS NULL OR :editorial = '' OR LOWER(l.editorial) = LOWER(:editorial))
          AND (:genero IS NULL OR :genero = '' OR LOWER(l.genero) = LOWER(:genero))
    """)
    List<Libro> filtrarLibros(
        @Param("titulo") String titulo,
        @Param("editorial") String editorial,
        @Param("genero") String genero,
        Sort sort
    );

    @Query("""
    SELECT new com.biblioteca.persistencia.proyeccion.ReporteCatalogoLibroDto(
        l.titulo,
        l.autor,
        l.isbn,
        l.genero,
        l.editorial,
        l.fechaPublicacion,
        COUNT(e.id)
    )
    FROM Libro l
    LEFT JOIN l.ejemplares e
    GROUP BY l.id, l.titulo, l.autor, l.isbn, l.genero, l.editorial, l.fechaPublicacion
    ORDER BY l.id ASC
    """)
    List<ReporteCatalogoLibroDto> obtenerDatosReporteCatalogoLibros();
}
