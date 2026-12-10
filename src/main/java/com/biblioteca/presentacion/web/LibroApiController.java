package com.biblioteca.presentacion.web;

import java.util.List;
import java.util.Optional;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.negocio.service.EjemplarService;
import com.biblioteca.negocio.service.LibroService;
import com.biblioteca.persistencia.entity.Ejemplar;
import com.biblioteca.persistencia.entity.Libro;
import com.biblioteca.presentacion.dto.request.LibroRequest;
import com.biblioteca.presentacion.dto.response.EjemplarResponse;
import com.biblioteca.presentacion.dto.response.LibroResponse;
import com.biblioteca.presentacion.mapper.EjemplarMapper;
import com.biblioteca.presentacion.mapper.LibroMapper;

@RestController
@RequestMapping("/api/libros")
@RequiredArgsConstructor
public class LibroApiController {

    private final LibroService libroService;

    private final EjemplarService ejemplarService;

    @GetMapping
    public ResponseEntity<List<LibroResponse>> obtenerLibros() {
        return ResponseEntity.ok(LibroMapper.toResponseList(libroService.listarLibros()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<LibroResponse> obtenerLibro(@PathVariable Long id) {
        return libroService.buscarLibroPorId(id)
                .map(LibroMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/slug/{slug}")
    public ResponseEntity<LibroResponse> obtenerLibroPorSlug(@PathVariable String slug) {
        return libroService.buscarPorSlug(slug)
                .map(LibroMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<LibroResponse> crearLibro(@Valid @RequestBody LibroRequest request) {
        Libro libroGuardado = libroService.guardarLibro(LibroMapper.toEntity(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(LibroMapper.toResponse(libroGuardado));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<LibroResponse> actualizarLibro(@PathVariable Long id, @Valid @RequestBody LibroRequest request) {
        if (request.id() == null || !request.id().equals(id)) {
            return ResponseEntity.badRequest().build();
        }
        if (libroService.buscarLibroPorId(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        Libro libroActualizado = libroService.guardarLibro(LibroMapper.toEntity(request));
        return ResponseEntity.ok(LibroMapper.toResponse(libroActualizado));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> eliminarLibro(@PathVariable Long id) {
        libroService.eliminarLibro(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/buscar")
    public ResponseEntity<List<LibroResponse>> buscarLibros(@RequestParam String nombreLibro) {
        return ResponseEntity.ok(LibroMapper.toResponseList(libroService.buscarPorTitulo(nombreLibro)));
    }

    @GetMapping("/editoriales")
    public ResponseEntity<List<String>> obtenerEditoriales() {
        return ResponseEntity.ok(libroService.obtenerEditoriales());
    }

    @GetMapping("/generos")
    public ResponseEntity<List<String>> obtenerGeneros() {
        return ResponseEntity.ok(libroService.obtenerGeneros());
    }

    @GetMapping("/{libroId}/ejemplares/disponibles")
    public ResponseEntity<List<EjemplarResponse>> listarEjemplaresDisponibles(@PathVariable Long libroId) {
        Optional<Libro> libroOpt = libroService.buscarLibroPorId(libroId);
        if (libroOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        List<Ejemplar> ejemplares = ejemplarService.listarEjemplaresDisponibles(libroOpt.get());
        return ResponseEntity.ok(EjemplarMapper.toResponseList(ejemplares));
    }

    @GetMapping("/filtrar")
    public ResponseEntity<List<LibroResponse>> filtrarLibros(
            @RequestParam(required = false) String titulo,
            @RequestParam(required = false) String editorial,
            @RequestParam(required = false) String genero,
            @RequestParam(required = false, defaultValue = "asc") String orden) {
        List<Libro> librosFiltrados = libroService.filtrarLibros(titulo, editorial, genero, orden);
        return ResponseEntity.ok(LibroMapper.toResponseList(librosFiltrados));
    }
}
