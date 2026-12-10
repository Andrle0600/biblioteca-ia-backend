package com.biblioteca.persistencia;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.biblioteca.IntegracionPostgresTest;
import com.biblioteca.negocio.service.DevolucionService;
import com.biblioteca.negocio.service.ReporteService;
import com.biblioteca.negocio.service.ReservaLibroService;
import com.biblioteca.persistencia.entity.Ejemplar;
import com.biblioteca.persistencia.entity.EstadoEjemplar;
import com.biblioteca.persistencia.entity.Libro;
import com.biblioteca.persistencia.entity.Reserva;
import com.biblioteca.persistencia.entity.Ubicacion;
import com.biblioteca.persistencia.entity.User;
import com.biblioteca.persistencia.proyeccion.ReporteCatalogoLibroDto;
import com.biblioteca.persistencia.proyeccion.ReporteDevolucionDto;
import com.biblioteca.persistencia.proyeccion.ReporteEjemplarDto;
import com.biblioteca.persistencia.proyeccion.ReportePrestamoDto;
import com.biblioteca.persistencia.repository.DevolucionRepository;
import com.biblioteca.persistencia.repository.EjemplarRepository;
import com.biblioteca.persistencia.repository.LibroRepository;
import com.biblioteca.persistencia.repository.ReservaLibroRepository;
import com.biblioteca.persistencia.repository.UbicacionRepository;
import com.biblioteca.persistencia.repository.UserRepository;
import com.biblioteca.persistencia.vector.LibroVectorStore;
import com.biblioteca.persistencia.vector.LibroVectorStore.LibroSimilar;

/**
 * Ejecuta contra PostgreSQL real las consultas que no se pueden probar con mocks:
 * las proyecciones JPQL de los reportes (SELECT new ...) y la búsqueda por
 * similitud de pgvector.
 */
class ConsultasPostgresIntegracionTests extends IntegracionPostgresTest {

    @Autowired private ReservaLibroService reservaService;
    @Autowired private DevolucionService devolucionService;
    @Autowired private ReporteService reporteService;

    @Autowired private UserRepository userRepository;
    @Autowired private LibroRepository libroRepository;
    @Autowired private UbicacionRepository ubicacionRepository;
    @Autowired private EjemplarRepository ejemplarRepository;
    @Autowired private ReservaLibroRepository reservaRepository;
    @Autowired private DevolucionRepository devolucionRepository;
    @Autowired private LibroVectorStore libroVectorStore;

    private Libro libro;
    private Ubicacion ubicacion;

    @BeforeEach
    void prepararPrestamoDevuelto() {
        libro = nuevoLibro("Cien años de soledad " + unico());

        ubicacion = new Ubicacion();
        ubicacion.setEstante("R-" + unico());
        ubicacion.setPosicion("2");
        ubicacion = ubicacionRepository.save(ubicacion);

        Ejemplar ejemplar = nuevoEjemplar(libro);

        User usuario = new User();
        usuario.setUsername("reporte-" + unico() + "@test.com");
        usuario.setPassword("x");
        usuario.setEnabled(true);
        usuario.setNombres("Ana");
        usuario.setApellidos("Reportes");
        Long usuarioId = userRepository.save(usuario).getId();

        Reserva reserva = reservaService.crearReserva(usuarioId, ejemplar.getId(), LocalDate.now());
        reservaService.entregarReserva(reserva.getId());
        devolucionService.registrarDevolucionConforme(reserva.getId());
    }

    @Test
    void reporteDeCatalogoIncluyeElLibro() {
        List<ReporteCatalogoLibroDto> filas = libroRepository.obtenerDatosReporteCatalogoLibros();

        assertThat(filas).isNotEmpty();
        assertThat(filas.toString()).contains(libro.getTitulo());
    }

    @Test
    void reporteDeEjemplaresIncluyeElEjemplar() {
        List<ReporteEjemplarDto> filas = ejemplarRepository.obtenerDatosReporteEjemplares();

        assertThat(filas.toString()).contains(libro.getTitulo());
    }

    @Test
    void reportesDePrestamosYDevolucionesFuncionanConYSinRango() {
        LocalDateTime desde = LocalDate.now().minusDays(1).atStartOfDay();
        LocalDateTime hasta = LocalDate.now().plusDays(1).atStartOfDay();

        List<ReportePrestamoDto> prestamos = reservaRepository.obtenerDatosReportePrestamos();
        List<ReportePrestamoDto> prestamosRango = reservaRepository.obtenerDatosReportePrestamosPorRango(desde, hasta);
        List<ReporteDevolucionDto> devoluciones = devolucionRepository.obtenerDatosReporteDevoluciones();
        List<ReporteDevolucionDto> devolucionesRango = devolucionRepository.obtenerDatosReporteDevolucionesPorRango(desde, hasta);

        assertThat(prestamos.toString()).contains(libro.getTitulo());
        assertThat(prestamosRango.toString()).contains(libro.getTitulo());
        assertThat(devoluciones.toString()).contains(libro.getTitulo());
        assertThat(devolucionesRango.toString()).contains(libro.getTitulo());
    }

    @Test
    void losReportesExcelSeGeneran() {
        LocalDate hoy = LocalDate.now();

        assertThat(reporteService.generarReporteCatalogoLibros()).isNotEmpty();
        assertThat(reporteService.generarReporteEjemplares()).isNotEmpty();
        assertThat(reporteService.generarReportePrestamos(hoy.minusDays(1), hoy)).isNotEmpty();
        assertThat(reporteService.generarReporteDevoluciones(hoy.minusDays(1), hoy)).isNotEmpty();
    }

    @Test
    void busquedaVectorialDevuelveElLibroMasParecidoPrimero() {
        Libro parecido = nuevoLibro("Parecido " + unico());
        Libro distinto = nuevoLibro("Distinto " + unico());
        nuevoEjemplar(parecido);
        nuevoEjemplar(distinto);

        libroVectorStore.guardar(parecido.getId(), vector(1f, 0f));
        libroVectorStore.guardar(distinto.getId(), vector(0f, 1f));
        // Guardar de nuevo actualiza el embedding (ON CONFLICT ... DO UPDATE) en lugar de fallar
        libroVectorStore.guardar(parecido.getId(), vector(1f, 0.01f));

        List<LibroSimilar> resultado = libroVectorStore.buscarSimilares(vector(1f, 0f), 50, List.of(), true);
        List<Long> ids = resultado.stream().map(LibroSimilar::id).toList();

        assertThat(ids).contains(parecido.getId(), distinto.getId());
        assertThat(ids.indexOf(parecido.getId())).isLessThan(ids.indexOf(distinto.getId()));
        assertThat(libroVectorStore.buscarSimilares(vector(1f, 0f), 50, List.of(parecido.getId()), true))
                .extracting(LibroSimilar::id)
                .doesNotContain(parecido.getId());
    }

    /** Vector de 1536 dimensiones (las de la columna) con solo las dos primeras posiciones distintas de 0. */
    private static float[] vector(float x, float y) {
        float[] v = new float[1536];
        v[0] = x;
        v[1] = y;
        return v;
    }

    private Libro nuevoLibro(String titulo) {
        Libro nuevo = new Libro();
        nuevo.setTitulo(titulo);
        nuevo.setAutor("Gabriel García Márquez");
        nuevo.setGenero("Novela");
        return libroRepository.save(nuevo);
    }

    private Ejemplar nuevoEjemplar(Libro deLibro) {
        Ejemplar ejemplar = new Ejemplar();
        ejemplar.setCodigoEjemplar("RP-" + unico());
        ejemplar.setEstado(EstadoEjemplar.DISPONIBLE);
        ejemplar.setLibro(deLibro);
        ejemplar.setUbicacion(ubicacion);
        return ejemplarRepository.save(ejemplar);
    }

    private static String unico() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
