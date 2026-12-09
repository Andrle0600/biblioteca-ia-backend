package com.biblioteca.presentacion.web;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.negocio.service.ReservaLibroService;
import com.biblioteca.negocio.service.UsuarioService;
import com.biblioteca.persistencia.entity.Reserva;
import com.biblioteca.persistencia.entity.User;
import com.biblioteca.presentacion.dto.ApiErrorResponse;

@CrossOrigin(origins = {"http://localhost:4200", "http://127.0.0.1:4200", "https://andrle0600.github.io","http://proyecto-ate-frontend-2026-010429757104-us-east-2-an.s3-website.us-east-2.amazonaws.com"}, allowCredentials = "true")
@RestController
@RequestMapping("/api/reservas")
public class ReservasLibroApiController {

    @Autowired
    private ReservaLibroService reservaService;

    @Autowired
    private UsuarioService usuarioService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<Reserva>> obtenerReservas() {
        return ResponseEntity.ok(reservaService.listarReservas());
    }

    @GetMapping("/pendientes")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<Reserva>> obtenerReservasPendientes(
            @RequestParam(value = "q", required = false) String q) {
        return ResponseEntity.ok(reservaService.buscarReservasPendientesPorLector(q));
    }

    @GetMapping("/entregadas")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<Reserva>> obtenerReservasEntregadas() {
        return ResponseEntity.ok(reservaService.listarReservasEntregadas());
    }

    @GetMapping("/pendientes/{codigoEjemplar}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<Reserva> obtenerReservaPendientePorCodigoEjemplar(@PathVariable String codigoEjemplar) {
        return reservaService.pendientesPorCodigo(codigoEjemplar)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/atrasadas")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<Reserva>> obtenerReservasRetrasadas() {
        return ResponseEntity.ok(reservaService.listarReservasRetrasadas());
    }

    @GetMapping("/recientes")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<Reserva>> obtenerReservasRecientes() {
        return ResponseEntity.ok(reservaService.listarReservasRecientes());
    }

    @GetMapping("/mis-reservas")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<Reserva>> obtenerMisReservas(Authentication authentication) {
        User usuario = usuarioService.buscarPorUsername(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        return ResponseEntity.ok(reservaService.listarReservasPorUsuario(usuario.getId()));
    }

    @GetMapping("/usuario/{usuarioId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<Reserva>> obtenerReservasPorUsuario(@PathVariable Long usuarioId) {
        return ResponseEntity.ok(reservaService.listarReservasPorUsuario(usuarioId));
    }

    @PostMapping("/crear")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Reserva> crearReserva(
            @RequestParam Long usuarioId,
            @RequestParam Long ejemplarId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaRecojo) {
        Reserva nuevaReserva = reservaService.crearReserva(usuarioId, ejemplarId, fechaRecojo);
        return ResponseEntity.status(HttpStatus.CREATED).body(nuevaReserva);
    }

    @PutMapping("/{id}/entregar")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<Reserva> entregarReserva(@PathVariable Long id) {
        return ResponseEntity.ok(reservaService.entregarReserva(id));
    }

    @PutMapping("/{id}/cancelar")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> cancelarReserva(@PathVariable Long id, Authentication authentication) {
        Reserva reserva = reservaService.buscarPorId(id)
                .orElse(null);
        if (reserva == null) {
            return ResponseEntity.notFound().build();
        }
        if (reserva.getUser() == null || !reserva.getUser().getUsername().equals(authentication.getName())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiErrorResponse("Solo el usuario que realizó la reserva puede cancelarla"));
        }
        return ResponseEntity.ok(reservaService.cancelarReserva(id));
    }
}
