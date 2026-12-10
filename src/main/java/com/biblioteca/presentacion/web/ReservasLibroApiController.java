package com.biblioteca.presentacion.web;

import java.time.LocalDate;
import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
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
import com.biblioteca.presentacion.dto.response.ApiErrorResponse;
import com.biblioteca.presentacion.dto.response.ReservaResponse;
import com.biblioteca.presentacion.mapper.ReservaMapper;
import com.biblioteca.negocio.exception.RecursoNoEncontradoException;

@RestController
@RequestMapping("/api/reservas")
@RequiredArgsConstructor
public class ReservasLibroApiController {

    private final ReservaLibroService reservaService;

    private final UsuarioService usuarioService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<ReservaResponse>> obtenerReservas() {
        return ResponseEntity.ok(ReservaMapper.toResponseList(reservaService.listarReservas()));
    }

    @GetMapping("/pendientes")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<ReservaResponse>> obtenerReservasPendientes(
            @RequestParam(value = "q", required = false) String q) {
        return ResponseEntity.ok(ReservaMapper.toResponseList(reservaService.buscarReservasPendientesPorLector(q)));
    }

    @GetMapping("/entregadas")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<ReservaResponse>> obtenerReservasEntregadas() {
        return ResponseEntity.ok(ReservaMapper.toResponseList(reservaService.listarReservasEntregadas()));
    }

    @GetMapping("/pendientes/{codigoEjemplar}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<ReservaResponse> obtenerReservaPendientePorCodigoEjemplar(@PathVariable String codigoEjemplar) {
        return reservaService.pendientesPorCodigo(codigoEjemplar)
                .map(ReservaMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/atrasadas")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<ReservaResponse>> obtenerReservasRetrasadas() {
        return ResponseEntity.ok(ReservaMapper.toResponseList(reservaService.listarReservasRetrasadas()));
    }

    @GetMapping("/recientes")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<ReservaResponse>> obtenerReservasRecientes() {
        return ResponseEntity.ok(ReservaMapper.toResponseList(reservaService.listarReservasRecientes()));
    }

    @GetMapping("/mis-reservas")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<ReservaResponse>> obtenerMisReservas(Authentication authentication) {
        User usuario = usuarioService.buscarPorUsername(authentication.getName())
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
        return ResponseEntity.ok(ReservaMapper.toResponseList(reservaService.listarReservasPorUsuario(usuario.getId())));
    }

    @GetMapping("/usuario/{usuarioId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<ReservaResponse>> obtenerReservasPorUsuario(@PathVariable Long usuarioId) {
        return ResponseEntity.ok(ReservaMapper.toResponseList(reservaService.listarReservasPorUsuario(usuarioId)));
    }

    @PostMapping("/crear")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ReservaResponse> crearReserva(
            @RequestParam Long usuarioId,
            @RequestParam Long ejemplarId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaRecojo) {
        Reserva nuevaReserva = reservaService.crearReserva(usuarioId, ejemplarId, fechaRecojo);
        return ResponseEntity.status(HttpStatus.CREATED).body(ReservaMapper.toResponse(nuevaReserva));
    }

    @PutMapping("/{id}/entregar")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<ReservaResponse> entregarReserva(@PathVariable Long id) {
        return ResponseEntity.ok(ReservaMapper.toResponse(reservaService.entregarReserva(id)));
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
        return ResponseEntity.ok(ReservaMapper.toResponse(reservaService.cancelarReserva(id)));
    }
}
