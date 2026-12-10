package com.biblioteca.presentacion.web;

import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.negocio.service.SancionService;
import com.biblioteca.negocio.service.UsuarioService;
import com.biblioteca.persistencia.entity.Sancion;
import com.biblioteca.persistencia.entity.User;
import com.biblioteca.presentacion.dto.response.EstadoSancionResponse;
import com.biblioteca.presentacion.dto.response.SancionResponse;
import com.biblioteca.presentacion.mapper.SancionMapper;
import com.biblioteca.negocio.exception.RecursoNoEncontradoException;

@RestController
@RequestMapping("/api/sanciones")
@RequiredArgsConstructor
public class SancionApiController {

    private final SancionService sancionService;

    private final UsuarioService usuarioService;

    @GetMapping("/pendientes")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<SancionResponse>> obtenerSancionesPendientes() {
        return ResponseEntity.ok(SancionMapper.toResponseList(sancionService.listarPendientes()));
    }

    @GetMapping("/usuario/{usuarioId}/pendientes")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<SancionResponse>> obtenerPendientesPorUsuario(@PathVariable Long usuarioId) {
        return ResponseEntity.ok(SancionMapper.toResponseList(sancionService.listarPendientesPorUsuario(usuarioId)));
    }

    @GetMapping("/usuario/{usuarioId}/estado")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<EstadoSancionResponse> obtenerEstadoPorUsuario(@PathVariable Long usuarioId) {
        List<Sancion> pendientes = sancionService.listarPendientesPorUsuario(usuarioId);
        return ResponseEntity.ok(new EstadoSancionResponse(!pendientes.isEmpty(), pendientes.size()));
    }

    @GetMapping("/mi-estado")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<EstadoSancionResponse> obtenerMiEstado(Authentication authentication) {
        User usuario = usuarioService.buscarPorUsername(authentication.getName())
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
        List<Sancion> pendientes = sancionService.listarPendientesPorUsuario(usuario.getId());
        return ResponseEntity.ok(new EstadoSancionResponse(!pendientes.isEmpty(), pendientes.size()));
    }

    @PutMapping("/{id}/cumplir")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<SancionResponse> cumplirSancion(@PathVariable Long id) {
        return ResponseEntity.ok(SancionMapper.toResponse(sancionService.cumplirSancion(id)));
    }
}
