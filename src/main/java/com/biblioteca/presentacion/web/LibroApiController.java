package com.biblioteca.presentacion.web;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.persistencia.entity.Ejemplar;
import com.biblioteca.persistencia.entity.Libro;
import com.biblioteca.negocio.service.EjemplarService;
import com.biblioteca.negocio.service.LibroService;

@CrossOrigin(origins = {"http://localhost:4200", "http://127.0.0.1:4200", "https://andrle0600.github.io","http://proyecto-ate-frontend-2026-010429757104-us-east-2-an.s3-website.us-east-2.amazonaws.com"}, allowCredentials = "true")
@RestController
@RequestMapping("/api/libros")
public class LibroApiController {

    @Autowired
    private LibroService libroService;

    @Autowired
    private EjemplarService ejemplarService;

    @GetMapping
    public ResponseEntity<List<Libro>> obtenerLibros() {
        return ResponseEntity.ok(libroService.listarLibros());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Libro> obtenerLibro(@PathVariable Long id) {
        return libroService.buscarLibroPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/slug/{slug}")
    public ResponseEntity<Libro> obtenerLibroPorSlug(@PathVariable String slug) {
        return libroService.buscarPorSlug(slug)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Libro> crearLibro(@RequestBody Libro libro) {
        Libro libroGuardado = libroService.guardarLibro(libro);
        return ResponseEntity.status(HttpStatus.CREATED).body(libroGuardado);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Libro> actualizarLibro(@PathVariable Long id, @RequestBody Libro libro) {
        if (libro.getId() == null || !libro.getId().equals(id)) {
            return ResponseEntity.badRequest().build();
        }
        if (libroService.buscarLibroPorId(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        Libro libroActualizado = libroService.guardarLibro(libro);
        return ResponseEntity.ok(libroActualizado);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> eliminarLibro(@PathVariable Long id) {
        libroService.eliminarLibro(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/buscar")
    public ResponseEntity<List<Libro>> buscarLibros(@RequestParam String nombreLibro) {
        return ResponseEntity.ok(libroService.buscarPorTitulo(nombreLibro));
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
    public ResponseEntity<List<Ejemplar>> listarEjemplaresDisponibles(@PathVariable Long libroId) {
        Optional<Libro> libroOpt = libroService.buscarLibroPorId(libroId);
        if (libroOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        List<Ejemplar> ejemplares = ejemplarService.listarEjemplaresDisponibles(libroOpt.get());
        return ResponseEntity.ok(ejemplares);
    }

    @GetMapping("/filtrar")
    public ResponseEntity<List<Libro>> filtrarLibros(
            @RequestParam(required = false) String titulo,
            @RequestParam(required = false) String editorial,
            @RequestParam(required = false) String genero,
            @RequestParam(required = false, defaultValue = "asc") String orden) {
        List<Libro> librosFiltrados = libroService.filtrarLibros(titulo, editorial, genero, orden);
        return ResponseEntity.ok(librosFiltrados);
    }
}
