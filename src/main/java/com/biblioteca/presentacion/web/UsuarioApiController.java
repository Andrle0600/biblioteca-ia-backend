package com.biblioteca.presentacion.web;

import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.presentacion.dto.response.AptitudReservaResponse;
import com.biblioteca.negocio.service.UsuarioService;
import com.biblioteca.presentacion.dto.response.UsuarioResponse;
import com.biblioteca.presentacion.mapper.UsuarioMapper;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioApiController {

    private final UsuarioService usuarioService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<UsuarioResponse>> obtenerUsuarios() {
        return ResponseEntity.ok(UsuarioMapper.toResponseList(usuarioService.listarUsuarios()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO') or isAuthenticated()")
    public ResponseEntity<UsuarioResponse> obtenerUsuarioPorId(@PathVariable Long id) {
        return usuarioService.buscarPorId(id)
                .map(UsuarioMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/activar")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<Void> activarUsuario(@PathVariable Long id) {
        return usuarioService.cambiarEstado(id, true)
                .map(u -> ResponseEntity.ok().<Void>build())
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/desactivar")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<Void> desactivarUsuario(@PathVariable Long id) {
        return usuarioService.cambiarEstado(id, false)
                .map(u -> ResponseEntity.ok().<Void>build())
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/buscar")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<UsuarioResponse>> buscarUsuarios(@RequestParam(value = "q", defaultValue = "") String q) {
        return ResponseEntity.ok(UsuarioMapper.toResponseList(usuarioService.buscarUsuarios(q)));
    }

    @GetMapping("/lectores")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<List<UsuarioResponse>> obtenerLectores(@RequestParam(value = "q", defaultValue = "") String q) {
        return ResponseEntity.ok(UsuarioMapper.toResponseList(usuarioService.buscarLectores(q)));
    }

    @GetMapping("/dni/{dni}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
    public ResponseEntity<UsuarioResponse> buscarPorDni(@PathVariable String dni) {
        return usuarioService.buscarPorDni(dni)
                .map(UsuarioMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/apto-reserva")
    @PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO') or isAuthenticated()")
    public ResponseEntity<AptitudReservaResponse> esAptoParaReserva(@PathVariable Long id) {
        return usuarioService.buscarPorId(id)
                .map(u -> ResponseEntity.ok(new AptitudReservaResponse(usuarioService.esAptoParaReserva(id))))
                .orElse(ResponseEntity.notFound().build());
    }
}
