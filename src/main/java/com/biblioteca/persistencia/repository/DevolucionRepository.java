package com.biblioteca.persistencia.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.biblioteca.persistencia.entity.Devolucion;

public interface DevolucionRepository extends JpaRepository<Devolucion, Long> {

    Optional<Devolucion> findByReservaId(Long reservaId);

    List<Devolucion> findByFechaDevolucionIsNull();
}
