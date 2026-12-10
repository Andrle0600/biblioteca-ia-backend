package com.biblioteca.presentacion.web;

import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.negocio.service.DanioService;
import com.biblioteca.presentacion.dto.response.DanioResponse;
import com.biblioteca.presentacion.mapper.DanioMapper;

@RestController
@RequestMapping("/api/danios")
@PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
@RequiredArgsConstructor
public class DanioApiController {

    private final DanioService danioService;

    @GetMapping
    public ResponseEntity<List<DanioResponse>> obtenerDanios() {
        return ResponseEntity.ok(DanioMapper.toResponseList(danioService.listarTodos()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DanioResponse> obtenerDanio(@PathVariable Long id) {
        return danioService.buscarPorId(id)
                .map(DanioMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/devolucion/{devolucionId}")
    public ResponseEntity<DanioResponse> obtenerPorDevolucion(@PathVariable Long devolucionId) {
        return danioService.buscarPorDevolucionId(devolucionId)
                .map(DanioMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
