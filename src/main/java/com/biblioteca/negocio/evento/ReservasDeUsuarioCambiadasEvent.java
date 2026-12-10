package com.biblioteca.negocio.evento;

/**
 * Las reservas de un usuario cambiaron (nueva reserva o devolución) y su perfil
 * vectorial de recomendaciones debe recalcularse.
 */
public record ReservasDeUsuarioCambiadasEvent(Long usuarioId) {
}
