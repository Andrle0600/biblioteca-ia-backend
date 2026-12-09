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
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.persistencia.entity.Ejemplar;
import com.biblioteca.persistencia.entity.EstadoEjemplar;
import com.biblioteca.persistencia.entity.Libro;
import com.biblioteca.persistencia.entity.Ubicacion;
import com.biblioteca.persistencia.repository.UbicacionRepository;
import com.biblioteca.negocio.service.EjemplarService;
import com.biblioteca.negocio.service.LibroService;

@CrossOrigin(origins = {"http://localhost:4200", "http://127.0.0.1:4200", "https://andrle0600.github.io","http://proyecto-ate-frontend-2026-010429757104-us-east-2-an.s3-website.us-east-2.amazonaws.com"}, allowCredentials = "true")
@RestController
@RequestMapping("/api/ejemplares")
public class EjemplarApiController {

    @Autowired
    private EjemplarService ejemplarService;

    @Autowired
    private LibroService libroService;

    @Autowired
    private UbicacionRepository ubicacionRepository;

    @GetMapping
    public ResponseEntity<List<Ejemplar>> obtenerEjemplares() {
        return ResponseEntity.ok(ejemplarService.listarEjemplares());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Ejemplar> obtenerEjemplar(@PathVariable Long id) {
        return ejemplarService.buscarEjemplarporId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Ejemplar> crearEjemplar(@RequestBody Ejemplar ejemplar) {
        // Verificar que el libro asociado existe
        if (ejemplar.getLibro() != null && ejemplar.getLibro().getId() != null) {
            Optional<Libro> libro = libroService.buscarLibroPorId(ejemplar.getLibro().getId());
            if (libro.isEmpty()) {
                return ResponseEntity.badRequest().build();
            }
            ejemplar.setLibro(libro.get());
        }

        // Resolver la ubicación desde su ID si viene referenciada
        if (ejemplar.getUbicacion() != null && ejemplar.getUbicacion().getId() != null) {
            Optional<Ubicacion> ubicacion = ubicacionRepository.findById(ejemplar.getUbicacion().getId());
            if (ubicacion.isEmpty()) {
                return ResponseEntity.badRequest().build();
            }
            ejemplar.setUbicacion(ubicacion.get());
        }

        Ejemplar ejemplarGuardado = ejemplarService.guardarEjemplar(ejemplar);
        return ResponseEntity.status(HttpStatus.CREATED).body(ejemplarGuardado);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Ejemplar> actualizarEjemplar(@PathVariable Long id, @RequestBody Ejemplar ejemplar) {
        if (ejemplar.getId() == null || !ejemplar.getId().equals(id)) {
            return ResponseEntity.badRequest().build();
        }

        // Verificar que el ejemplar existe
        Optional<Ejemplar> ejemplarExistente = ejemplarService.buscarEjemplarporId(id);
        if (ejemplarExistente.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        // Mantener la relación con el libro original si no se proporciona uno nuevo
        if (ejemplar.getLibro() == null) {
            ejemplar.setLibro(ejemplarExistente.get().getLibro());
        } else if (ejemplar.getLibro().getId() != null) {
            Optional<Libro> libro = libroService.buscarLibroPorId(ejemplar.getLibro().getId());
            if (libro.isEmpty()) {
                return ResponseEntity.badRequest().build();
            }
            ejemplar.setLibro(libro.get());
        }

        // Resolver la ubicación desde su ID si viene referenciada
        if (ejemplar.getUbicacion() != null && ejemplar.getUbicacion().getId() != null) {
            Optional<Ubicacion> ubicacion = ubicacionRepository.findById(ejemplar.getUbicacion().getId());
            if (ubicacion.isEmpty()) {
                return ResponseEntity.badRequest().build();
            }
            ejemplar.setUbicacion(ubicacion.get());
        } else if (ejemplar.getUbicacion() == null) {
            // Mantener la ubicación existente si no se envía una nueva
            ejemplar.setUbicacion(ejemplarExistente.get().getUbicacion());
        }

        Ejemplar ejemplarActualizado = ejemplarService.guardarEjemplar(ejemplar);
        return ResponseEntity.ok(ejemplarActualizado);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> eliminarEjemplar(@PathVariable Long id) {
        ejemplarService.eliminarEjemplar(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/libro/{libroId}")
    public ResponseEntity<List<Ejemplar>> obtenerEjemplaresPorLibro(@PathVariable Long libroId) {
        if (libroService.buscarLibroPorId(libroId).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(ejemplarService.listarPorLibroId(libroId));
    }

    @GetMapping("/estados")
    public ResponseEntity<List<EstadoEjemplar>> obtenerEstadosEjemplar() {
        return ResponseEntity.ok(ejemplarService.getEstados());
    }

    @GetMapping("/disponibles")
    public ResponseEntity<List<Ejemplar>> obtenerEjemplaresDisponibles() {
        return ResponseEntity.ok(ejemplarService.listarEjemplaresDisponibles());
    }

    @GetMapping("/disponibles-por-libro/{libroId}")
    public ResponseEntity<List<Ejemplar>> obtenerEjemplaresDisponiblesPorLibro(@PathVariable Long libroId) {
        Optional<Libro> libro = libroService.buscarLibroPorId(libroId);
        if (libro.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(ejemplarService.listarEjemplaresDisponibles(libro.get()));
    }

    @GetMapping("/existe-disponible-por-libro/{libroId}")
    public ResponseEntity<Boolean> existeEjemplarDisponiblePorLibro(@PathVariable Long libroId) {
        Optional<Libro> libro = libroService.buscarLibroPorId(libroId);
        if (libro.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(ejemplarService.hayEjemplarDisponiblePorLibro(libro.get()));
    }

    @GetMapping("/ubicaciones")
    public ResponseEntity<List<Ubicacion>> obtenerUbicaciones() {
        return ResponseEntity.ok(ubicacionRepository.findAll());
    }
}
