package com.biblioteca.persistencia.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.biblioteca.persistencia.entity.Danio;

@Repository
public interface DanioRepository extends JpaRepository<Danio, Long> {

    Optional<Danio> findByDevolucionId(Long devolucionId);

    boolean existsByDevolucionId(Long devolucionId);
}
