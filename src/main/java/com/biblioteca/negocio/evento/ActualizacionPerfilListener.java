package com.biblioteca.negocio.evento;

import lombok.RequiredArgsConstructor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.biblioteca.negocio.service.PerfilVectorService;

/**
 * Recalcula el perfil vectorial del usuario cuando cambian sus reservas.
 *
 * Se ejecuta DESPUÉS de que la transacción de la reserva o devolución se confirma,
 * y en una transacción propia. Así, si falla el SQL del perfil (por ejemplo, porque
 * falta la tabla de pgvector), PostgreSQL no aborta la transacción principal y la
 * reserva o devolución se guarda igual. El perfil es opcional: un error solo se registra.
 */
@Component
@RequiredArgsConstructor
public class ActualizacionPerfilListener {

    private static final Logger log = LoggerFactory.getLogger(ActualizacionPerfilListener.class);

    private final PerfilVectorService perfilVectorService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void alCambiarReservas(ReservasDeUsuarioCambiadasEvent evento) {
        try {
            perfilVectorService.actualizarPerfil(evento.usuarioId());
        } catch (Exception e) {
            log.warn("No se pudo actualizar el perfil vectorial del usuario {}: {}", evento.usuarioId(), e.getMessage());
        }
    }
}
