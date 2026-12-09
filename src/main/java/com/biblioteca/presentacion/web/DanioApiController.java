package com.biblioteca.presentacion.web;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.negocio.service.DanioService;
import com.biblioteca.persistencia.entity.Danio;

@CrossOrigin(origins = {"http://localhost:4200", "http://127.0.0.1:4200", "https://andrle0600.github.io","http://proyecto-ate-frontend-2026-010429757104-us-east-2-an.s3-website.us-east-2.amazonaws.com"}, allowCredentials = "true")
@RestController
@RequestMapping("/api/danios")
@PreAuthorize("hasAnyRole('ADMIN', 'BIBLIOTECARIO')")
public class DanioApiController {

    @Autowired
    private DanioService danioService;

    @GetMapping
    public ResponseEntity<List<Danio>> obtenerDanios() {
        return ResponseEntity.ok(danioService.listarTodos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Danio> obtenerDanio(@PathVariable Long id) {
        return danioService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/devolucion/{devolucionId}")
    public ResponseEntity<Danio> obtenerPorDevolucion(@PathVariable Long devolucionId) {
        return danioService.buscarPorDevolucionId(devolucionId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
