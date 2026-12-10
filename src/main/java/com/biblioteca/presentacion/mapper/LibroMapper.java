package com.biblioteca.presentacion.mapper;

import static com.biblioteca.presentacion.mapper.MapperUtils.lista;
import static com.biblioteca.presentacion.mapper.MapperUtils.siExiste;

import java.util.List;

import com.biblioteca.persistencia.entity.Libro;
import com.biblioteca.presentacion.dto.request.LibroRequest;
import com.biblioteca.presentacion.dto.response.LibroResponse;
import com.biblioteca.presentacion.dto.response.LibroResumenResponse;

public final class LibroMapper {

    private LibroMapper() {
    }

    public static LibroResponse toResponse(Libro libro) {
        return siExiste(libro, l -> new LibroResponse(
                l.getId(), l.getTitulo(), l.getAutor(), l.getIsbn(), l.getEditorial(), l.getGenero(),
                l.getFechaPublicacion(), l.getDescripcion(), l.getImagenUrl(), l.getSlug(),
                lista(l.getEjemplares(), EjemplarMapper::toResponse)));
    }

    public static List<LibroResponse> toResponseList(List<Libro> libros) {
        return lista(libros, LibroMapper::toResponse);
    }

    public static LibroResumenResponse toResumen(Libro libro) {
        return siExiste(libro, l -> new LibroResumenResponse(
                l.getId(), l.getTitulo(), l.getAutor(), l.getIsbn(), l.getEditorial(), l.getGenero(),
                l.getFechaPublicacion(), l.getDescripcion(), l.getImagenUrl(), l.getSlug()));
    }

    /** Entidad con los datos del request; si trae id, el servicio la trata como actualización. */
    public static Libro toEntity(LibroRequest request) {
        Libro libro = new Libro();
        libro.setId(request.id());
        libro.setTitulo(request.titulo());
        libro.setAutor(request.autor());
        libro.setIsbn(request.isbn());
        libro.setEditorial(request.editorial());
        libro.setGenero(request.genero());
        libro.setFechaPublicacion(request.fechaPublicacion());
        libro.setDescripcion(request.descripcion());
        libro.setImagenUrl(request.imagenUrl());
        libro.setSlug(request.slug());
        return libro;
    }
}
