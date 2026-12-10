package com.biblioteca.negocio.exception;

/** El recurso indicado en la ruta (por ejemplo /reservas/{id}) no existe. Se responde con HTTP 404. */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
