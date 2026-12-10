package com.biblioteca.negocio.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.biblioteca.negocio.exception.RecursoNoEncontradoException;
import com.biblioteca.persistencia.entity.Danio;
import com.biblioteca.persistencia.entity.Sancion;
import com.biblioteca.persistencia.repository.SancionRepository;

@Service
@RequiredArgsConstructor
public class SancionService {

    private final SancionRepository sancionRepository;

    public boolean tieneSancionPendiente(Long usuarioId) {
        return sancionRepository.existeSancionPendientePorUsuario(usuarioId);
    }

    public boolean tieneSancionPendientePorEjemplar(Long ejemplarId) {
        return sancionRepository.existeSancionPendientePorEjemplar(ejemplarId);
    }

    public boolean tieneSancionPendientePorLibro(Long libroId) {
        return sancionRepository.existeSancionPendientePorLibro(libroId);
    }

    public List<Sancion> listarPendientesPorUsuario(Long usuarioId) {
        return sancionRepository.listarSancionesPendientesPorUsuario(usuarioId);
    }

    public List<Sancion> listarPendientes() {
        return sancionRepository.findByCumplidaFalse();
    }

    public Optional<Sancion> buscarPorId(Long id) {
        return sancionRepository.findById(id);
    }

    public Optional<Sancion> buscarPorDanioId(Long danioId) {
        return sancionRepository.findByDanioId(danioId);
    }

    @Transactional
    public Sancion crearSancionPorDanio(Danio danio) {
        if (danio == null || danio.getId() == null) {
            throw new IllegalArgumentException("El daño debe existir antes de generar la sanción");
        }
        if (sancionRepository.findByDanioId(danio.getId()).isPresent()) {
            throw new IllegalStateException("El daño ya tiene una sanción asociada");
        }

        Sancion sancion = new Sancion();
        sancion.setDanio(danio);
        sancion.setFechaSancion(LocalDateTime.now());
        sancion.setCumplida(false);

        Sancion guardada = sancionRepository.save(sancion);
        danio.setSancion(guardada);
        return guardada;
    }

    @Transactional
    public Sancion cumplirSancion(Long sancionId) {
        Sancion sancion = sancionRepository.findById(sancionId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Sanción no encontrada"));

        if (sancion.isCumplida()) {
            throw new IllegalStateException("La sanción ya se encuentra cumplida");
        }

        sancion.setCumplida(true);
        return sancionRepository.save(sancion);
    }
}
