package com.biblioteca.presentacion.mapper;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;

final class MapperUtils {

    private MapperUtils() {
    }

    /** Convierte una colección (que puede ser null) en una lista; null se convierte en lista vacía. */
    static <E, D> List<D> lista(Collection<E> origen, Function<E, D> conversion) {
        if (origen == null) {
            return List.of();
        }
        return origen.stream().map(conversion).toList();
    }

    /** Aplica la conversión solo si el valor no es null. */
    static <E, D> D siExiste(E valor, Function<E, D> conversion) {
        return valor == null ? null : conversion.apply(valor);
    }
}
