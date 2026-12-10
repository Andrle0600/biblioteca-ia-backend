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
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.negocio.service.EjemplarService;
import com.biblioteca.negocio.service.LibroService;
import com.biblioteca.negocio.service.UbicacionService;
import com.biblioteca.persistencia.entity.Ejemplar;
import com.biblioteca.persistencia.entity.EstadoEjemplar;
import com.biblioteca.persistencia.entity.Libro;
import com.biblioteca.presentacion.dto.request.EjemplarRequest;
import com.biblioteca.presentacion.dto.response.EjemplarResponse;
import com.biblioteca.presentacion.dto.response.UbicacionResponse;
import com.biblioteca.presentacion.mapper.EjemplarMapper;
import com.biblioteca.presentacion.mapper.UbicacionMapper;

@RestController
@RequestMapping("/api/ejemplares")
@RequiredArgsConstructor
public class EjemplarApiController {

    private final EjemplarService ejemplarService;

    private final LibroService libroService;

    private final UbicacionService ubicacionService;

    @GetMapping
    public ResponseEntity<List<EjemplarResponse>> obtenerEjemplares() {
        return ResponseEntity.ok(EjemplarMapper.toResponseList(ejemplarService.listarEjemplares()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EjemplarResponse> obtenerEjemplar(@PathVariable Long id) {
        return ejemplarService.buscarEjemplarporId(id)
                .map(EjemplarMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EjemplarResponse> crearEjemplar(@Valid @RequestBody EjemplarRequest request) {
        // El servicio valida que el libro y la ubicación existan
        Ejemplar ejemplarGuardado = ejemplarService.guardarEjemplar(EjemplarMapper.toEntity(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(EjemplarMapper.toResponse(ejemplarGuardado));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EjemplarResponse> actualizarEjemplar(@PathVariable Long id, @Valid @RequestBody EjemplarRequest request) {
        if (request.id() == null || !request.id().equals(id)) {
            return ResponseEntity.badRequest().build();
        }
        if (ejemplarService.buscarEjemplarporId(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        // El servicio conserva el libro y, si no se envía una nueva, la ubicación actual
        Ejemplar ejemplarActualizado = ejemplarService.guardarEjemplar(EjemplarMapper.toEntity(request));
        return ResponseEntity.ok(EjemplarMapper.toResponse(ejemplarActualizado));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> eliminarEjemplar(@PathVariable Long id) {
        ejemplarService.eliminarEjemplar(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/libro/{libroId}")
    public ResponseEntity<List<EjemplarResponse>> obtenerEjemplaresPorLibro(@PathVariable Long libroId) {
        if (libroService.buscarLibroPorId(libroId).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(EjemplarMapper.toResponseList(ejemplarService.listarPorLibroId(libroId)));
    }

    @GetMapping("/estados")
    public ResponseEntity<List<EstadoEjemplar>> obtenerEstadosEjemplar() {
        return ResponseEntity.ok(ejemplarService.getEstados());
    }

    @GetMapping("/disponibles")
    public ResponseEntity<List<EjemplarResponse>> obtenerEjemplaresDisponibles() {
        return ResponseEntity.ok(EjemplarMapper.toResponseList(ejemplarService.listarEjemplaresDisponibles()));
    }

    @GetMapping("/disponibles-por-libro/{libroId}")
    public ResponseEntity<List<EjemplarResponse>> obtenerEjemplaresDisponiblesPorLibro(@PathVariable Long libroId) {
        Optional<Libro> libro = libroService.buscarLibroPorId(libroId);
        if (libro.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(EjemplarMapper.toResponseList(ejemplarService.listarEjemplaresDisponibles(libro.get())));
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
    public ResponseEntity<List<UbicacionResponse>> obtenerUbicaciones() {
        return ResponseEntity.ok(UbicacionMapper.toResponseList(ubicacionService.listarUbicaciones()));
    }
}
