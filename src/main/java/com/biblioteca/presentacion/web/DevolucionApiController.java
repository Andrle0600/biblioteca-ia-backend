package com.biblioteca.presentacion.web;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.negocio.service.DevolucionService;
import com.biblioteca.persistencia.entity.Devolucion;
import com.biblioteca.presentacion.dto.DevolucionRequest;

@CrossOrigin(origins = {"http://localhost:4200", "http://127.0.0.1:4200", "https://andrle0600.github.io","http://proyecto-ate-frontend-2026-010429757104-us-east-2-an.s3-website.us-east-2.amazonaws.com"}, allowCredentials = "true")
@RestController
@RequestMapping("/api/devoluciones")
@PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
public class DevolucionApiController {

    @Autowired
    private DevolucionService devolucionService;

    @GetMapping
    public ResponseEntity<List<Devolucion>> obtenerDevoluciones() {
        return ResponseEntity.ok(devolucionService.listarTodas());
    }

    @GetMapping("/pendientes")
    public ResponseEntity<List<Devolucion>> obtenerDevolucionesPendientes() {
        return ResponseEntity.ok(devolucionService.listarDevolucionesPendientes());
    }

    @GetMapping("/atrasadas")
    public ResponseEntity<List<Devolucion>> obtenerDevolucionesAtrasadas() {
        return ResponseEntity.ok(devolucionService.listarDevolucionesAtrasadas());
    }

    @GetMapping("/reserva/{reservaId}")
    public ResponseEntity<Devolucion> obtenerPorReserva(@PathVariable Long reservaId) {
        return devolucionService.buscarPorReservaId(reservaId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/pendientes/codigo/{codigoEjemplar}")
    public ResponseEntity<Devolucion> obtenerPendientePorCodigo(@PathVariable String codigoEjemplar) {
        return devolucionService.buscarPendientePorCodigoEjemplar(codigoEjemplar)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/registrar/{reservaId}")
    public ResponseEntity<Devolucion> registrarDevolucion(
            @PathVariable Long reservaId,
            @RequestBody DevolucionRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("El cuerpo de la devolución es obligatorio");
        }
        Devolucion guardada = request.conforme()
                ? devolucionService.registrarDevolucionConforme(reservaId)
                : devolucionService.registrarDevolucionConDanio(reservaId, request.descripcionDanio(), request.grave());
        return ResponseEntity.ok(guardada);
    }
}
