package com.biblioteca.negocio.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.biblioteca.persistencia.entity.EstadoReservaLibro;
import com.biblioteca.persistencia.entity.Libro;
import com.biblioteca.persistencia.repository.LibroRepository;
import com.biblioteca.persistencia.repository.ReservaLibroRepository;

@Service
public class LibroService {

    private static final List<EstadoReservaLibro> ESTADOS_ACTIVOS = List.of(
            EstadoReservaLibro.PENDIENTE,
            EstadoReservaLibro.ENTREGADO,
            EstadoReservaLibro.CON_RETRASO
    );

    @Autowired
    private LibroRepository libroRepository;

    @Autowired
    private ReservaLibroRepository reservaRepository;

    @Autowired
    private SancionService sancionService;

    public List<Libro> listarLibros() {
        return libroRepository.findAll();
    }

    public List<Libro> listarLibrosAsc() {
        return libroRepository.findAllByOrderByTituloAsc();
    }

    public List<Libro> listarLibrosDesc() {
        return libroRepository.findAllByOrderByTituloDesc();
    }

    @Transactional
    public Libro guardarLibro(Libro libro) {
        if (libro.getTitulo() == null || libro.getTitulo().isBlank()) {
            throw new IllegalArgumentException("El título del libro es obligatorio");
        }

        if (libro.getId() != null) {
            return actualizarLibroExistente(libro);
        }

        if (libro.getSlug() == null || libro.getSlug().isBlank()) {
            libro.setSlug(generarSlugUnico(libro.getTitulo(), null));
        } else if (libroRepository.findBySlug(libro.getSlug()).isPresent()) {
            libro.setSlug(generarSlugUnico(libro.getTitulo(), null));
        }

        return libroRepository.save(libro);
    }

    public Optional<Libro> buscarLibroPorId(Long id) {
        return libroRepository.findById(id);
    }

    @Transactional
    public void eliminarLibro(Long id) {
        if (!libroRepository.existsById(id)) {
            throw new IllegalArgumentException("Libro no encontrado");
        }
        if (reservaRepository.existsByEjemplarLibroIdAndEstadoIn(id, ESTADOS_ACTIVOS)) {
            throw new IllegalStateException("No se puede eliminar un libro con reservas o préstamos activos");
        }
        if (sancionService.tieneSancionPendientePorLibro(id)) {
            throw new IllegalStateException("No se puede eliminar un libro con sanciones pendientes asociadas");
        }
        libroRepository.deleteById(id);
    }

    @Transactional
    public void actualizar(Libro libroActualizado) {
        actualizarLibroExistente(libroActualizado);
    }

    private Libro actualizarLibroExistente(Libro datos) {
        Libro libroExistente = libroRepository.findById(datos.getId())
                .orElseThrow(() -> new IllegalArgumentException("Libro no encontrado"));

        libroExistente.setTitulo(datos.getTitulo());
        libroExistente.setAutor(datos.getAutor());
        libroExistente.setIsbn(datos.getIsbn());
        libroExistente.setEditorial(datos.getEditorial());
        libroExistente.setGenero(datos.getGenero());
        libroExistente.setDescripcion(datos.getDescripcion());
        libroExistente.setImagenUrl(datos.getImagenUrl());
        libroExistente.setFechaPublicacion(datos.getFechaPublicacion());

        if (datos.getSlug() != null && !datos.getSlug().isBlank()
                && !libroRepository.existsBySlugAndIdNot(datos.getSlug(), libroExistente.getId())) {
            libroExistente.setSlug(datos.getSlug());
        } else {
            libroExistente.setSlug(generarSlugUnico(datos.getTitulo(), libroExistente.getId()));
        }

        return libroRepository.save(libroExistente);
    }

    public List<Libro> buscarPorTitulo(String titulo) {
        return libroRepository.buscarPorTitulo(titulo);
    }

    public Optional<Libro> buscarPorSlug(String slug) {
        return libroRepository.findBySlug(slug);
    }

    // generar identificadores para url
    public String generarSlug(String texto) {
        return texto.toLowerCase()
                .replaceAll("[^a-z0-9\\s]", "")
                .replaceAll("\\s+", "-")
                .replaceAll("-{2,}", "-")
                .replaceAll("^-|-$", "");
    }

    private String generarSlugUnico(String titulo, Long idActual) {
        String baseSlug = generarSlug(titulo);
        String slug = baseSlug;
        int contador = 1;

        while ((idActual == null && libroRepository.findBySlug(slug).isPresent())
                || (idActual != null && libroRepository.existsBySlugAndIdNot(slug, idActual))) {
            slug = baseSlug + "-" + contador;
            contador++;
        }

        return slug;
    }

    public List<String> obtenerEditoriales() {
        return libroRepository.findDistinctEditoriales();
    }

    public List<String> obtenerGeneros() {
        return libroRepository.findDistinctGeneros();
    }

    public List<Libro> filtrarLibros(String titulo, String editorial, String genero, String orden) {
        String tituloFiltro = normalizarFiltro(titulo);
        String editorialFiltro = normalizarFiltro(editorial);
        String generoFiltro = normalizarFiltro(genero);
        Sort sort = "desc".equalsIgnoreCase(orden)
                ? Sort.by(Sort.Direction.DESC, "titulo")
                : Sort.by(Sort.Direction.ASC, "titulo");

        return libroRepository.filtrarLibros(tituloFiltro, editorialFiltro, generoFiltro, sort);
    }

    private String normalizarFiltro(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }
}
