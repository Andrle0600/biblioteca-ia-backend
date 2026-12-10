package com.biblioteca.presentacion.web;

import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.negocio.service.DevolucionService;
import com.biblioteca.persistencia.entity.Devolucion;
import com.biblioteca.presentacion.dto.request.DevolucionRequest;
import com.biblioteca.presentacion.dto.response.DevolucionResponse;
import com.biblioteca.presentacion.mapper.DevolucionMapper;

@RestController
@RequestMapping("/api/devoluciones")
@PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
@RequiredArgsConstructor
public class DevolucionApiController {

    private final DevolucionService devolucionService;

    @GetMapping
    public ResponseEntity<List<DevolucionResponse>> obtenerDevoluciones() {
        return ResponseEntity.ok(DevolucionMapper.toResponseList(devolucionService.listarTodas()));
    }

    @GetMapping("/pendientes")
    public ResponseEntity<List<DevolucionResponse>> obtenerDevolucionesPendientes() {
        return ResponseEntity.ok(DevolucionMapper.toResponseList(devolucionService.listarDevolucionesPendientes()));
    }

    @GetMapping("/atrasadas")
    public ResponseEntity<List<DevolucionResponse>> obtenerDevolucionesAtrasadas() {
        return ResponseEntity.ok(DevolucionMapper.toResponseList(devolucionService.listarDevolucionesAtrasadas()));
    }

    @GetMapping("/reserva/{reservaId}")
    public ResponseEntity<DevolucionResponse> obtenerPorReserva(@PathVariable Long reservaId) {
        return devolucionService.buscarPorReservaId(reservaId)
                .map(DevolucionMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/pendientes/codigo/{codigoEjemplar}")
    public ResponseEntity<DevolucionResponse> obtenerPendientePorCodigo(@PathVariable String codigoEjemplar) {
        return devolucionService.buscarPendientePorCodigoEjemplar(codigoEjemplar)
                .map(DevolucionMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/registrar/{reservaId}")
    public ResponseEntity<DevolucionResponse> registrarDevolucion(
            @PathVariable Long reservaId,
            @RequestBody DevolucionRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("El cuerpo de la devolución es obligatorio");
        }
        Devolucion guardada = request.conforme()
                ? devolucionService.registrarDevolucionConforme(reservaId)
                : devolucionService.registrarDevolucionConDanio(reservaId, request.descripcionDanio(), request.grave());
        return ResponseEntity.ok(DevolucionMapper.toResponse(guardada));
    }
}
