package com.biblioteca;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import com.biblioteca.negocio.service.PerfilVectorService;

/**
 * Base de los tests de integración: arranca la aplicación completa contra un
 * PostgreSQL + pgvector real en Docker (la misma imagen que el README).
 *
 * - El esquema lo crea Flyway desde src/main/resources/db/migration, así que
 *   estos tests también comprueban que las migraciones funcionan y que las
 *   entidades coinciden con las tablas (ddl-auto=validate).
 * - Todas las clases que heredan de aquí comparten el mismo contexto de Spring
 *   y el mismo contenedor, por eso solo se arranca una vez.
 * - Si Docker no está disponible, estos tests se omiten (no fallan).
 */
@SpringBootTest
@Import(IntegracionPostgresTest.ContenedorPostgres.class)
@Testcontainers(disabledWithoutDocker = true)
public abstract class IntegracionPostgresTest {

    /** El perfil vectorial llama a Gemini: en los tests solo se comprueba que se pide recalcular. */
    @MockitoBean
    protected PerfilVectorService perfilVectorService;

    @TestConfiguration(proxyBeanMethods = false)
    static class ContenedorPostgres {

        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer(
                    DockerImageName.parse("pgvector/pgvector:pg18").asCompatibleSubstituteFor("postgres"));
        }
    }
}
