package com.biblioteca.negocio.evento;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import com.biblioteca.negocio.service.PerfilVectorService;

/** El perfil vectorial se recalcula solo cuando la transacción de la reserva ya se confirmó. */
class ActualizacionPerfilListenerTests {

    /** Gestor de transacciones sin base de datos: solo ejecuta el ciclo begin/commit/rollback. */
    static class TransaccionesFalsas extends AbstractPlatformTransactionManager {
        @Override protected Object doGetTransaction() { return new Object(); }
        @Override protected void doBegin(Object transaction, TransactionDefinition definition) { }
        @Override protected void doCommit(DefaultTransactionStatus status) { }
        @Override protected void doRollback(DefaultTransactionStatus status) { }
    }

    @Configuration
    @EnableTransactionManagement
    static class Config {
        @Bean PlatformTransactionManager transactionManager() { return new TransaccionesFalsas(); }
        @Bean ActualizacionPerfilListener listener(PerfilVectorService perfil) { return new ActualizacionPerfilListener(perfil); }
    }

    private PerfilVectorService perfil;
    private AnnotationConfigApplicationContext contexto;
    private TransactionTemplate transaccion;

    @BeforeEach
    void iniciar() {
        perfil = mock(PerfilVectorService.class);
        contexto = new AnnotationConfigApplicationContext();
        // Se registra ya construido para que Spring no intente inyectar dependencias en el mock
        contexto.getBeanFactory().registerSingleton("perfilVectorService", perfil);
        contexto.register(Config.class);
        contexto.refresh();
        transaccion = new TransactionTemplate(contexto.getBean(PlatformTransactionManager.class));
    }

    @AfterEach
    void cerrar() {
        contexto.close();
    }

    @Test
    void seActualizaDespuesDelCommitYNoAntes() {
        transaccion.executeWithoutResult(estado -> {
            contexto.publishEvent(new ReservasDeUsuarioCambiadasEvent(7L));
            verify(perfil, never()).actualizarPerfil(7L);
        });
        verify(perfil).actualizarPerfil(7L);
    }

    @Test
    void siLaTransaccionHaceRollbackNoSeActualiza() {
        transaccion.executeWithoutResult(estado -> {
            contexto.publishEvent(new ReservasDeUsuarioCambiadasEvent(7L));
            estado.setRollbackOnly();
        });
        verify(perfil, never()).actualizarPerfil(7L);
    }

    @Test
    void unErrorDelPerfilNoLlegaAQuienHizoLaReserva() {
        doThrow(new RuntimeException("relation \"perfil_vector\" does not exist")).when(perfil).actualizarPerfil(7L);
        assertDoesNotThrow(() -> transaccion.executeWithoutResult(
                estado -> contexto.publishEvent(new ReservasDeUsuarioCambiadasEvent(7L))));
        verify(perfil).actualizarPerfil(7L);
    }

    @Test
    void sinTransaccionSeActualizaDeInmediato() {
        contexto.publishEvent(new ReservasDeUsuarioCambiadasEvent(7L));
        verify(perfil).actualizarPerfil(7L);
    }
}
