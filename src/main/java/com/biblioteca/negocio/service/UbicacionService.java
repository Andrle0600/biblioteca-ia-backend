package com.biblioteca.negocio.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.biblioteca.persistencia.entity.Ubicacion;
import com.biblioteca.persistencia.repository.UbicacionRepository;

@Service
public class UbicacionService {

    @Autowired
    private UbicacionRepository ubicacionRepository;

    public List<Ubicacion> listarUbicaciones() {
        return ubicacionRepository.findAll();
    }

    public Optional<Ubicacion> buscarPorId(Long id) {
        return ubicacionRepository.findById(id);
    }

    /**
     * @deprecated Ubicacion es un catálogo predefinido; se mantiene temporalmente para UbicacionApiController.
     */
    @Deprecated
    public Ubicacion guardarUbicacion(Ubicacion ubicacion) {
        throw new UnsupportedOperationException("El catálogo de ubicaciones es predefinido y no permite altas ni ediciones");
    }

    /**
     * @deprecated Ubicacion es un catálogo predefinido; se mantiene temporalmente para UbicacionApiController.
     */
    @Deprecated
    public void eliminarUbicacion(Long id) {
        throw new UnsupportedOperationException("El catálogo de ubicaciones es predefinido y no permite eliminaciones");
    }
}
