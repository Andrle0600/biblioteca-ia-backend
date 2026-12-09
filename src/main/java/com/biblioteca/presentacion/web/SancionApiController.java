package com.biblioteca.presentacion.web;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.negocio.service.SancionService;
import com.biblioteca.negocio.service.UsuarioService;
import com.biblioteca.persistencia.entity.Sancion;
import com.biblioteca.persistencia.entity.User;
import com.biblioteca.presentacion.dto.EstadoSancionResponse;

@CrossOrigin(origins = {"http://localhost:4200", "http://127.0.0.1:4200", "https://andrle0600.github.io","http://proyecto-ate-frontend-2026-010429757104-us-east-2-an.s3-website.us-east-2.amazonaws.com"}, allowCredentials = "true")
@RestController
@RequestMapping("/api/sanciones")
public class SancionApiController {

    @Autowired
    private SancionService sancionService;

    @Autowired
    private UsuarioService usuarioService;

    @GetMapping("/pendientes")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<Sancion>> obtenerSancionesPendientes() {
        return ResponseEntity.ok(sancionService.listarPendientes());
    }

    @GetMapping("/usuario/{usuarioId}/pendientes")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<Sancion>> obtenerPendientesPorUsuario(@PathVariable Long usuarioId) {
        return ResponseEntity.ok(sancionService.listarPendientesPorUsuario(usuarioId));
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
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        List<Sancion> pendientes = sancionService.listarPendientesPorUsuario(usuario.getId());
        return ResponseEntity.ok(new EstadoSancionResponse(!pendientes.isEmpty(), pendientes.size()));
    }

    @PutMapping("/{id}/cumplir")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<Sancion> cumplirSancion(@PathVariable Long id) {
        return ResponseEntity.ok(sancionService.cumplirSancion(id));
    }
}
