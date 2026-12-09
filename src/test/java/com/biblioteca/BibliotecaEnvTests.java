package com.biblioteca;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BibliotecaEnvTests {
    @TempDir Path temporal;

    @Test
    void encuentraEnvDelBackendAlArrancarDesdeLaCarpetaPadre() throws Exception {
        Path backend = Files.createDirectories(temporal.resolve("biblioteca-ia-backend"));
        Path clases = Files.createDirectories(backend.resolve("target/classes"));
        Path env = Files.writeString(backend.resolve(".env"), "CLAVE_DE_PRUEBA=local");

        assertEquals(env, BibliotecaApplication.localizarEnvLocal(temporal, clases));
    }

    @Test
    void conservaEnvDelDirectorioDeTrabajoSiExiste() throws Exception {
        Path clases = Files.createDirectories(temporal.resolve("target/classes"));
        Path env = Files.writeString(temporal.resolve(".env"), "CLAVE_DE_PRUEBA=local");

        assertEquals(env, BibliotecaApplication.localizarEnvLocal(temporal, clases));
    }

    @Test
    void encuentraEnvDelProyectoParaJarEnTarget() throws Exception {
        Path backend = Files.createDirectories(temporal.resolve("backend"));
        Path jar = Files.createDirectories(backend.resolve("target")).resolve("biblioteca.jar");
        Files.createFile(jar);
        Path env = Files.writeString(backend.resolve(".env"), "CLAVE_DE_PRUEBA=local");

        assertEquals(env, BibliotecaApplication.localizarEnvLocal(temporal, jar));
    }

    @Test
    void encuentraEnvJuntoAlJarDesplegado() throws Exception {
        Path despliegue = Files.createDirectories(temporal.resolve("despliegue"));
        Path jar = Files.createFile(despliegue.resolve("biblioteca.jar"));
        Path env = Files.writeString(despliegue.resolve(".env"), "CLAVE_DE_PRUEBA=local");

        assertEquals(env, BibliotecaApplication.localizarEnvLocal(temporal, jar));
    }

    @Test
    void sinEnvPermiteUsarVariablesDeEntorno() throws Exception {
        Path clases = Files.createDirectories(temporal.resolve("target/classes"));
        assertNull(BibliotecaApplication.localizarEnvLocal(temporal, clases));
    }
}
