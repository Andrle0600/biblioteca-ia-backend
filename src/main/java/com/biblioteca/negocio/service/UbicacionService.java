package com.biblioteca.negocio.service;

import java.util.List;
import java.util.Optional;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import com.biblioteca.persistencia.entity.Ubicacion;
import com.biblioteca.persistencia.repository.UbicacionRepository;

@Service
@RequiredArgsConstructor
public class UbicacionService {

    private final UbicacionRepository ubicacionRepository;

    public List<Ubicacion> listarUbicaciones() {
        return ubicacionRepository.findAll();
    }

    public Optional<Ubicacion> buscarPorId(Long id) {
        return ubicacionRepository.findById(id);
    }

    public Ubicacion guardarUbicacion(Ubicacion ubicacion) {
        return ubicacionRepository.save(ubicacion);
    }

    /** Actualiza estante y posición de una ubicación existente. Devuelve vacío si no existe. */
    public Optional<Ubicacion> actualizarUbicacion(Long id, Ubicacion datos) {
        return ubicacionRepository.findById(id).map(existente -> {
            existente.setEstante(datos.getEstante());
            existente.setPosicion(datos.getPosicion());
            return ubicacionRepository.save(existente);
        });
    }

    public void eliminarUbicacion(Long id) {
        ubicacionRepository.deleteById(id);
    }
}
