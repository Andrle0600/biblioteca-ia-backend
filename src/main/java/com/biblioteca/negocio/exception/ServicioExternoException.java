package com.biblioteca.negocio.exception;

/** Falló un servicio externo (por ejemplo, Gemini). Se responde con HTTP 502. */
public class ServicioExternoException extends RuntimeException {

    public ServicioExternoException(String mensaje) {
        super(mensaje);
    }

    public ServicioExternoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
