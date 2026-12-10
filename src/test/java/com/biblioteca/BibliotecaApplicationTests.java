package com.biblioteca;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Arranque completo de la aplicación contra PostgreSQL real.
 * Si falla, revisar primero las migraciones de Flyway y las entidades JPA.
 */
class BibliotecaApplicationTests extends IntegracionPostgresTest {

	@Autowired
	private Flyway flyway;

	@Autowired
	private JdbcTemplate jdbc;

	@Test
	void contextLoads() {
	}

	@Test
	void flywayAplicaTodasLasMigraciones() {
		MigrationInfo[] aplicadas = flyway.info().applied();

		assertThat(aplicadas).isNotEmpty();
		assertThat(aplicadas).allSatisfy(m -> assertThat(m.getState().isFailed()).isFalse());
		assertThat(flyway.info().pending()).isEmpty();
		assertThat(aplicadas[0].getVersion().getVersion()).isEqualTo("1");
	}

	@Test
	void elEsquemaTieneLasTablasDeJpaYLasVectoriales() {
		List<String> tablas = jdbc.queryForList(
				"SELECT table_name FROM information_schema.tables WHERE table_schema = 'public'", String.class);

		assertThat(tablas).contains(
				"usuarios", "role", "user_role", "libro", "ejemplar", "ubicacion", "reserva",
				"devolucion", "danio", "sancion", "chat_interaccion",
				"libro_vector", "perfil_vector_usuario");
	}

	@Test
	void laExtensionPgvectorEstaInstalada() {
		Map<String, Object> extension = jdbc.queryForMap(
				"SELECT extname FROM pg_extension WHERE extname = 'vector'");

		assertThat(extension).containsEntry("extname", "vector");
	}
}
