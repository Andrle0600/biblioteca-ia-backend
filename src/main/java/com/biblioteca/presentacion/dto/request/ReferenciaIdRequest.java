package com.biblioteca.presentacion.dto.request;

/** Referencia a otra entidad solo por su id, por ejemplo {@code "libro": {"id": 5}}. */
public record ReferenciaIdRequest(Long id) {
}
