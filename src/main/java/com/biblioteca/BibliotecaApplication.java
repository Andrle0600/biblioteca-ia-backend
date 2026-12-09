package com.biblioteca;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BibliotecaApplication {

	public static void main(String[] args) {
		cargarEnvLocal();
		SpringApplication.run(BibliotecaApplication.class, args);
	}

	/**
	 * Carga el archivo .env de la raiz del backend (si existe) como propiedades
	 * del sistema, para no tener que configurar variables de entorno a mano en
	 * desarrollo. Las variables de entorno reales tienen prioridad sobre el archivo.
	 */
	private static void cargarEnvLocal() {
		Path ubicacionAplicacion;
		try {
			ubicacionAplicacion = Path.of(BibliotecaApplication.class.getProtectionDomain()
					.getCodeSource().getLocation().toURI());
		} catch (URISyntaxException e) {
			throw new IllegalStateException("No se pudo localizar el directorio del backend", e);
		}
		Path envFile = localizarEnvLocal(Path.of("").toAbsolutePath(), ubicacionAplicacion);
		if (envFile == null) {
			return;
		}
		try (var reader = Files.newBufferedReader(envFile, StandardCharsets.UTF_8)) {
			String linea;
			while ((linea = reader.readLine()) != null) {
				linea = linea.trim();
				if (linea.isEmpty() || linea.startsWith("#")) {
					continue;
				}
				int separador = linea.indexOf('=');
				if (separador <= 0) {
					continue;
				}
				String clave = linea.substring(0, separador).trim();
				String valor = linea.substring(separador + 1).trim();
				if (valor.length() >= 2 && valor.startsWith("\"") && valor.endsWith("\"")) {
					valor = valor.substring(1, valor.length() - 1);
				}
				if (System.getenv(clave) == null && System.getProperty(clave) == null) {
					System.setProperty(clave, valor);
				}
			}
		} catch (IOException e) {
			// Archivo .env ilegible: se ignora silenciosamente
		}
	}

	/** También encuentra el .env si el IDE arranca desde la carpeta que contiene ambos proyectos. */
	static Path localizarEnvLocal(Path directorioTrabajo, Path ubicacionAplicacion) {
		Path envTrabajo = directorioTrabajo.resolve(".env");
		if (Files.isRegularFile(envTrabajo)) {
			return envTrabajo;
		}
		Path directorioAplicacion = Files.isDirectory(ubicacionAplicacion)
				? ubicacionAplicacion : ubicacionAplicacion.getParent();
		if (directorioAplicacion == null) {
			return null;
		}
		if (directorioAplicacion.endsWith(Path.of("target", "classes"))) {
			directorioAplicacion = directorioAplicacion.getParent().getParent();
		} else if (directorioAplicacion.getFileName() != null
				&& directorioAplicacion.getFileName().toString().equals("target")) {
			directorioAplicacion = directorioAplicacion.getParent();
		}
		Path envAplicacion = directorioAplicacion.resolve(".env");
		return Files.isRegularFile(envAplicacion) ? envAplicacion : null;
	}

}
