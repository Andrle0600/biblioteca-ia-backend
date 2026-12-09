package com.biblioteca.presentacion.web;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.persistencia.entity.Reserva;
import com.biblioteca.negocio.service.ReservaLibroService;

@CrossOrigin(origins = {"http://localhost:4200", "http://127.0.0.1:4200", "https://andrle0600.github.io","http://proyecto-ate-frontend-2026-010429757104-us-east-2-an.s3-website.us-east-2.amazonaws.com"}, allowCredentials = "true")
@RestController
@RequestMapping("/api/reservas")
public class ReservasLibroApiController {

    @Autowired
    private ReservaLibroService reservaService;

    // Obtener todas las reservas
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<Reserva>> obtenerReservas() {
        return ResponseEntity.ok(reservaService.listarReservas());
    }

    // Obtener reservas pendientes
    @GetMapping("/pendientes")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<Reserva>> obtenerReservasPendientes() {
        return ResponseEntity.ok(reservaService.listarReservasPendientes());
    }

    //buscar por código
    @GetMapping("/pendientes/{codigoEjemplar}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<Reserva> obtenerReservaPendientePorCodigoEjemplar(@PathVariable String codigoEjemplar) {
        return reservaService.pendientesPorCodigo(codigoEjemplar)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Obtener reservas atrasadas
    @GetMapping("/atrasadas")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<Reserva>> obtenerReservasRetrasadas() {
        return ResponseEntity.ok(reservaService.listarReservasRetrasadas());
    }

    // Obtener las 10 más recientes (para dashboard)
    @GetMapping("/recientes")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<Reserva>> obtenerReservasRecientes() {
        return ResponseEntity.ok(reservaService.listarReservasRecientes());
    }

    // Crear nueva reserva
    @PostMapping("/crear")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Reserva> crearReserva(
            @RequestParam Long usuarioId,
            @RequestParam Long ejemplarId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaRecojo) {

        try {
            Reserva nuevaReserva = reservaService.crearReserva(usuarioId, ejemplarId, fechaRecojo);
            return ResponseEntity.status(HttpStatus.CREATED).body(nuevaReserva);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    /*// Actualizar una reserva existente (Devolución)
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('BIBLIOTECARIO', 'ADMIN')")
    public ResponseEntity<Reserva> actualizarReserva(@PathVariable Long id, @RequestBody Reserva reservaActualizada) {
        if (!id.equals(reservaActualizada.getId())) {
            return ResponseEntity.badRequest().build();
        }
        Reserva actualizada = reservaService.devolverReserva(reservaActualizada);
        return ResponseEntity.ok(actualizada);
    }*/
}
