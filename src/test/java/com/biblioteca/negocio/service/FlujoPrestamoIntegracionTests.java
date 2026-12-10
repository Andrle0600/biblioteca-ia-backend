package com.biblioteca.negocio.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.biblioteca.IntegracionPostgresTest;
import com.biblioteca.negocio.exception.RecursoNoEncontradoException;
import com.biblioteca.persistencia.entity.Ejemplar;
import com.biblioteca.persistencia.entity.EstadoEjemplar;
import com.biblioteca.persistencia.entity.Libro;
import com.biblioteca.persistencia.entity.Reserva;
import com.biblioteca.persistencia.entity.Ubicacion;
import com.biblioteca.persistencia.entity.User;
import com.biblioteca.persistencia.repository.EjemplarRepository;
import com.biblioteca.persistencia.repository.LibroRepository;
import com.biblioteca.persistencia.repository.UbicacionRepository;
import com.biblioteca.persistencia.repository.UserRepository;

/**
 * Flujo completo de un préstamo contra PostgreSQL real:
 * reserva → entrega → devolución (conforme o con daño) → sanción.
 *
 * Los estados se comprueban leyendo directamente de la base de datos, para
 * verificar lo que realmente quedó guardado al confirmar cada transacción.
 */
class FlujoPrestamoIntegracionTests extends IntegracionPostgresTest {

    @Autowired private ReservaLibroService reservaService;
    @Autowired private DevolucionService devolucionService;
    @Autowired private SancionService sancionService;

    @Autowired private UserRepository userRepository;
    @Autowired private LibroRepository libroRepository;
    @Autowired private UbicacionRepository ubicacionRepository;
    @Autowired private EjemplarRepository ejemplarRepository;
    @Autowired private JdbcTemplate jdbc;

    private Long usuarioId;
    private Libro libro;
    private Ubicacion ubicacion;

    @BeforeEach
    void prepararDatos() {
        clearInvocations(perfilVectorService);

        User usuario = new User();
        usuario.setUsername("lector-" + unico() + "@test.com");
        usuario.setPassword("x");
        usuario.setEnabled(true);
        usuario.setNombres("Lector");
        usuario.setApellidos("De Prueba");
        usuarioId = userRepository.save(usuario).getId();

        libro = new Libro();
        libro.setTitulo("Libro " + unico());
        libro.setAutor("Autor de prueba");
        libro.setGenero("Novela");
        libro = libroRepository.save(libro);

        ubicacion = new Ubicacion();
        ubicacion.setEstante("E-" + unico());
        ubicacion.setPosicion("1");
        ubicacion = ubicacionRepository.save(ubicacion);
    }

    @Test
    void reservaEntregaYDevolucionConforme() {
        Long ejemplarId = nuevoEjemplar();

        Reserva reserva = reservaService.crearReserva(usuarioId, ejemplarId, LocalDate.now());
        assertThat(estadoReserva(reserva.getId())).isEqualTo("PENDIENTE");
        assertThat(estadoEjemplar(ejemplarId)).isEqualTo("RESERVADO");
        // El perfil se recalcula después de confirmar la transacción de la reserva
        verify(perfilVectorService).actualizarPerfil(usuarioId);

        reservaService.entregarReserva(reserva.getId());
        assertThat(estadoReserva(reserva.getId())).isEqualTo("ENTREGADO");
        assertThat(estadoEjemplar(ejemplarId)).isEqualTo("PRESTADO");
        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM devolucion WHERE reserva_id = ? AND fecha_devolucion IS NULL",
                Integer.class, reserva.getId())).isEqualTo(1);

        devolucionService.registrarDevolucionConforme(reserva.getId());
        assertThat(estadoReserva(reserva.getId())).isEqualTo("DEVUELTO");
        assertThat(estadoEjemplar(ejemplarId)).isEqualTo("DISPONIBLE");
        assertThat(jdbc.queryForObject(
                "SELECT conforme FROM devolucion WHERE reserva_id = ?", Boolean.class, reserva.getId())).isTrue();
        assertThat(sancionService.tieneSancionPendiente(usuarioId)).isFalse();
    }

    @Test
    void devolucionConDanioGeneraSancionQueBloqueaNuevasReservasHastaCumplirse() {
        Long ejemplarId = nuevoEjemplar();
        Reserva reserva = reservaService.crearReserva(usuarioId, ejemplarId, LocalDate.now());
        reservaService.entregarReserva(reserva.getId());

        devolucionService.registrarDevolucionConDanio(reserva.getId(), "  Páginas arrancadas  ", true);

        assertThat(estadoReserva(reserva.getId())).isEqualTo("DEVUELTO");
        assertThat(estadoEjemplar(ejemplarId)).isEqualTo("EN_REPARACION");
        assertThat(jdbc.queryForObject(
                "SELECT d.descripcion FROM danio d JOIN devolucion dv ON dv.id = d.devolucion_id WHERE dv.reserva_id = ?",
                String.class, reserva.getId())).isEqualTo("Páginas arrancadas");
        assertThat(sancionService.tieneSancionPendiente(usuarioId)).isTrue();

        Long otroEjemplar = nuevoEjemplar();
        assertThatThrownBy(() -> reservaService.crearReserva(usuarioId, otroEjemplar, LocalDate.now()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sanción pendiente");

        Long sancionId = sancionService.listarPendientesPorUsuario(usuarioId).get(0).getId();
        sancionService.cumplirSancion(sancionId);

        Reserva nueva = reservaService.crearReserva(usuarioId, otroEjemplar, LocalDate.now());
        assertThat(estadoReserva(nueva.getId())).isEqualTo("PENDIENTE");
    }

    @Test
    void cancelarReservaLiberaElEjemplar() {
        Long ejemplarId = nuevoEjemplar();
        Reserva reserva = reservaService.crearReserva(usuarioId, ejemplarId, LocalDate.now());

        reservaService.cancelarReserva(reserva.getId());

        assertThat(estadoReserva(reserva.getId())).isEqualTo("CANCELADO");
        assertThat(estadoEjemplar(ejemplarId)).isEqualTo("DISPONIBLE");
    }

    @Test
    void unUsuarioNoPuedeTenerDosReservasActivas() {
        reservaService.crearReserva(usuarioId, nuevoEjemplar(), LocalDate.now());
        Long segundo = nuevoEjemplar();

        assertThatThrownBy(() -> reservaService.crearReserva(usuarioId, segundo, LocalDate.now()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("reserva o préstamo activo");
        assertThat(estadoEjemplar(segundo)).isEqualTo("DISPONIBLE");
    }

    @Test
    void unEjemplarReservadoNoSePuedeReservarOtraVez() {
        Long ejemplarId = nuevoEjemplar();
        reservaService.crearReserva(usuarioId, ejemplarId, LocalDate.now());

        User otro = new User();
        otro.setUsername("otro-" + unico() + "@test.com");
        otro.setPassword("x");
        otro.setEnabled(true);
        Long otroId = userRepository.save(otro).getId();

        assertThatThrownBy(() -> reservaService.crearReserva(otroId, ejemplarId, LocalDate.now()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no está disponible");
    }

    @Test
    void reservaFallidaNoDejaCambiosNiRecalculaElPerfil() {
        Long ejemplarId = nuevoEjemplar();
        long reservasAntes = contarReservas();

        assertThatThrownBy(() -> reservaService.crearReserva(usuarioId, ejemplarId, LocalDate.now().minusDays(1)))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(contarReservas()).isEqualTo(reservasAntes);
        assertThat(estadoEjemplar(ejemplarId)).isEqualTo("DISPONIBLE");
        verify(perfilVectorService, never()).actualizarPerfil(usuarioId);
    }

    @Test
    void entregarUnaReservaInexistenteDevuelveRecursoNoEncontrado() {
        assertThatThrownBy(() -> reservaService.entregarReserva(Long.MAX_VALUE))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void noSePuedeDevolverUnaReservaQueNoFueEntregada() {
        Reserva reserva = reservaService.crearReserva(usuarioId, nuevoEjemplar(), LocalDate.now());

        assertThatThrownBy(() -> devolucionService.registrarDevolucionConforme(reserva.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(estadoReserva(reserva.getId())).isEqualTo("PENDIENTE");
    }

    private Long nuevoEjemplar() {
        Ejemplar ejemplar = new Ejemplar();
        ejemplar.setCodigoEjemplar("EJ-" + unico());
        ejemplar.setEstado(EstadoEjemplar.DISPONIBLE);
        ejemplar.setLibro(libro);
        ejemplar.setUbicacion(ubicacion);
        return ejemplarRepository.save(ejemplar).getId();
    }

    private String estadoReserva(Long id) {
        return jdbc.queryForObject("SELECT estado FROM reserva WHERE id = ?", String.class, id);
    }

    private String estadoEjemplar(Long id) {
        return jdbc.queryForObject("SELECT estado FROM ejemplar WHERE id = ?", String.class, id);
    }

    private long contarReservas() {
        return jdbc.queryForObject("SELECT count(*) FROM reserva", Long.class);
    }

    private static String unico() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
