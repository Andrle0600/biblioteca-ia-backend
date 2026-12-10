package com.biblioteca.presentacion.web;

import java.util.List;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.negocio.service.UbicacionService;
import com.biblioteca.persistencia.entity.Ubicacion;
import com.biblioteca.presentacion.dto.request.UbicacionRequest;
import com.biblioteca.presentacion.dto.response.UbicacionResponse;
import com.biblioteca.presentacion.mapper.UbicacionMapper;

@RestController
@RequestMapping("/api/ubicaciones")
@RequiredArgsConstructor
public class UbicacionApiController {

    private final UbicacionService ubicacionService;

    @GetMapping
    public ResponseEntity<List<UbicacionResponse>> obtenerUbicaciones() {
        return ResponseEntity.ok(UbicacionMapper.toResponseList(ubicacionService.listarUbicaciones()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UbicacionResponse> obtenerUbicacion(@PathVariable Long id) {
        return ubicacionService.buscarPorId(id)
                .map(UbicacionMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<UbicacionResponse> crearUbicacion(@Valid @RequestBody UbicacionRequest request) {
        Ubicacion guardada = ubicacionService.guardarUbicacion(UbicacionMapper.toEntity(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(UbicacionMapper.toResponse(guardada));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UbicacionResponse> actualizarUbicacion(@PathVariable Long id, @Valid @RequestBody UbicacionRequest request) {
        if (request.id() == null || !request.id().equals(id)) {
            return ResponseEntity.badRequest().build();
        }
        return ubicacionService.actualizarUbicacion(id, UbicacionMapper.toEntity(request))
                .map(UbicacionMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarUbicacion(@PathVariable Long id) {
        if (ubicacionService.buscarPorId(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        ubicacionService.eliminarUbicacion(id);
        return ResponseEntity.noContent().build();
    }
}
