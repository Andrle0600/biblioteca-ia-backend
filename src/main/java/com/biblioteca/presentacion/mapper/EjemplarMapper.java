package com.biblioteca.presentacion.mapper;

import static com.biblioteca.presentacion.mapper.MapperUtils.lista;
import static com.biblioteca.presentacion.mapper.MapperUtils.siExiste;

import java.util.List;

import com.biblioteca.persistencia.entity.Ejemplar;
import com.biblioteca.persistencia.entity.Libro;
import com.biblioteca.persistencia.entity.Ubicacion;
import com.biblioteca.presentacion.dto.request.EjemplarRequest;
import com.biblioteca.presentacion.dto.request.ReferenciaIdRequest;
import com.biblioteca.presentacion.dto.response.EjemplarEnUbicacionResponse;
import com.biblioteca.presentacion.dto.response.EjemplarResponse;

public final class EjemplarMapper {

    private EjemplarMapper() {
    }

    public static EjemplarResponse toResponse(Ejemplar ejemplar) {
        return siExiste(ejemplar, e -> new EjemplarResponse(
                e.getId(), e.getCodigoEjemplar(), e.getEstado(),
                UbicacionMapper.toResumen(e.getUbicacion()),
                LibroMapper.toResumen(e.getLibro())));
    }

    public static List<EjemplarResponse> toResponseList(List<Ejemplar> ejemplares) {
        return lista(ejemplares, EjemplarMapper::toResponse);
    }

    static EjemplarEnUbicacionResponse toEnUbicacion(Ejemplar ejemplar) {
        return new EjemplarEnUbicacionResponse(
                ejemplar.getId(), ejemplar.getCodigoEjemplar(), ejemplar.getEstado(),
                LibroMapper.toResumen(ejemplar.getLibro()));
    }

    /**
     * Entidad con los datos del request. El libro y la ubicación van solo con su id:
     * el servicio valida que existan y los carga.
     */
    public static Ejemplar toEntity(EjemplarRequest request) {
        Ejemplar ejemplar = new Ejemplar();
        ejemplar.setId(request.id());
        ejemplar.setCodigoEjemplar(request.codigoEjemplar());
        ejemplar.setEstado(request.estado());
        ejemplar.setLibro(libroConId(request.libro()));
        ejemplar.setUbicacion(ubicacionConId(request.ubicacion()));
        return ejemplar;
    }

    private static Libro libroConId(ReferenciaIdRequest referencia) {
        if (referencia == null || referencia.id() == null) {
            return null;
        }
        Libro libro = new Libro();
        libro.setId(referencia.id());
        return libro;
    }

    private static Ubicacion ubicacionConId(ReferenciaIdRequest referencia) {
        if (referencia == null || referencia.id() == null) {
            return null;
        }
        Ubicacion ubicacion = new Ubicacion();
        ubicacion.setId(referencia.id());
        return ubicacion;
    }
}
