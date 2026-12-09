package com.biblioteca.negocio.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.biblioteca.persistencia.entity.Danio;
import com.biblioteca.persistencia.entity.Devolucion;
import com.biblioteca.persistencia.repository.DanioRepository;

@Service
public class DanioService {

    @Autowired
    private DanioRepository danioRepository;

    @Autowired
    private SancionService sancionService;

    public List<Danio> listarTodos() {
        return danioRepository.findAll();
    }

    public Optional<Danio> buscarPorId(Long id) {
        return danioRepository.findById(id);
    }

    public Optional<Danio> buscarPorDevolucionId(Long devolucionId) {
        return danioRepository.findByDevolucionId(devolucionId);
    }

    @Transactional
    public Danio registrarDanioConSancion(Devolucion devolucion, String descripcion, boolean grave) {
        if (devolucion == null || devolucion.getId() == null) {
            throw new IllegalArgumentException("La devolución debe existir antes de registrar el daño");
        }
        if (descripcion == null || descripcion.isBlank()) {
            throw new IllegalArgumentException("La descripción del daño es obligatoria");
        }
        if (danioRepository.existsByDevolucionId(devolucion.getId())) {
            throw new IllegalStateException("La devolución ya tiene un daño registrado");
        }

        Danio danio = new Danio();
        danio.setDevolucion(devolucion);
        danio.setDescripcion(descripcion.trim());
        danio.setGrave(grave);

        Danio guardado = danioRepository.save(danio);
        devolucion.setDanio(guardado);
        sancionService.crearSancionPorDanio(guardado);

        return guardado;
    }
}
