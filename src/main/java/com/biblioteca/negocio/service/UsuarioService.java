package com.biblioteca.negocio.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.biblioteca.persistencia.entity.User;
import com.biblioteca.persistencia.repository.UserRepository;

@Service
public class UsuarioService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SancionService sancionService;

    @Autowired
    private ReservaLibroService reservaLibroService;

    public List<User> listarUsuarios() {
        return userRepository.findAll();
    }

    public List<User> listarLectores() {
        return userRepository.listarLectores();
    }

    public Optional<User> buscarPorId(Long id) {
        return userRepository.findById(id);
    }

    public Optional<User> buscarPorDni(String dni) {
        return userRepository.findByDni(dni);
    }

    public Optional<User> buscarPorUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public boolean esAptoParaReserva(Long usuarioId) {
        return userRepository.findById(usuarioId)
                .map(user -> user.isEnabled() && !sancionService.tieneSancionPendiente(usuarioId))
                .orElse(false);
    }

    @Transactional
    public Optional<User> cambiarEstado(Long id, boolean enabled) {
        return userRepository.findById(id).map(user -> {
            user.setEnabled(enabled);
            User guardado = userRepository.save(user);
            if (!enabled) {
                reservaLibroService.cancelarReservasPendientesDeUsuario(id);
            }
            return guardado;
        });
    }

    public List<User> buscarUsuarios(String termino) {
        if (termino == null || termino.trim().isEmpty()) {
            return listarUsuarios();
        }
        return userRepository.buscarUsuarios(termino.trim());
    }

    public List<User> buscarLectores(String termino) {
        if (termino == null || termino.trim().isEmpty()) {
            return listarLectores();
        }
        return userRepository.buscarLectores(termino.trim());
    }
}
