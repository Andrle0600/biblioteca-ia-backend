package com.biblioteca.presentacion.mapper;

import static com.biblioteca.presentacion.mapper.MapperUtils.lista;

import java.util.List;

import com.biblioteca.persistencia.entity.ChatInteraccion;
import com.biblioteca.presentacion.dto.response.ChatMensajeResponse;

public final class ChatMapper {

    private ChatMapper() {
    }

    public static List<ChatMensajeResponse> toResponseList(List<ChatInteraccion> mensajes) {
        return lista(mensajes, m -> new ChatMensajeResponse(
                m.getId(), UsuarioMapper.toResumen(m.getUser()), m.getRolMensaje(), m.getContenido(), m.getFechaHora()));
    }
}
