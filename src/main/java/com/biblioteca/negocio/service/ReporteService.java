package com.biblioteca.negocio.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.streaming.SXSSFSheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.apache.poi.xssf.usermodel.DefaultIndexedColorMap;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.biblioteca.persistencia.entity.EstadoEjemplar;
import com.biblioteca.persistencia.entity.EstadoReservaLibro;
import com.biblioteca.persistencia.repository.DevolucionRepository;
import com.biblioteca.persistencia.repository.EjemplarRepository;
import com.biblioteca.persistencia.repository.LibroRepository;
import com.biblioteca.persistencia.repository.ReservaLibroRepository;
import com.biblioteca.presentacion.dto.ReporteCatalogoLibroDto;
import com.biblioteca.presentacion.dto.ReporteDevolucionDto;
import com.biblioteca.presentacion.dto.ReporteEjemplarDto;
import com.biblioteca.presentacion.dto.ReportePrestamoDto;

@Service
public class ReporteService {

    private static final int VENTANA_STREAMING_FILAS = 200;
    private static final int ANCHO_MINIMO_CARACTERES = 10;
    private static final int MARGEN_ANCHO_CARACTERES = 4;
    private static final int MAX_CARACTERES_COLUMNA_EXCEL = 255;

    private static final DateTimeFormatter FORMATO_FECHA_TEXTO = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final LocalDateTime LIMITE_MIN_FECHA = LocalDate.of(1, 1, 1).atStartOfDay();
    private static final LocalDateTime LIMITE_MAX_FECHA_EXCLUSIVA = LocalDate.of(9999, 12, 31).atTime(23, 59, 59);

    private static final String TEXTO_NO_APLICA = "No aplica";
    private static final String TEXTO_NO_DEVUELTO = "No devuelto";
    private static final String TEXTO_NO_REGISTRADO = "No registrado";

    private static final String HOJA_CATALOGO_LIBROS = "Catálogo de libros";
    private static final String[] ENCABEZADOS_CATALOGO_LIBROS = {
            "Título",
            "Autor",
            "ISBN",
            "Género",
            "Editorial",
            "Fecha de publicación",
            "Total de ejemplares"
    };

    private static final String HOJA_EJEMPLARES = "Ejemplares";
    private static final String[] ENCABEZADOS_EJEMPLARES = {
            "Código del ejemplar",
            "Título",
            "Estado",
            "Estante",
            "Posición",
            "Veces prestado",
            "Daños registrados"
    };

    private static final String HOJA_PRESTAMOS = "Préstamos";
    private static final String[] ENCABEZADOS_PRESTAMOS = {
            "Lector",
            "Título",
            "Estado",
            "Fecha de reserva",
            "Fecha de entrega",
            "Fecha de devolución",
            "Días en poder del lector"
    };

    private static final String HOJA_DEVOLUCIONES = "Devoluciones";
    private static final String[] ENCABEZADOS_DEVOLUCIONES = {
            "Lector",
            "Teléfono",
            "Correo",
            "Título",
            "Código del ejemplar",
            "Estado actual del ejemplar",
            "Fecha de entrega",
            "Fecha de devolución",
            "Conforme",
            "Gravedad del daño",
            "Estado de la sanción",
            "Fecha de sanción"
    };

    @Autowired
    private LibroRepository libroRepository;

    @Autowired
    private EjemplarRepository ejemplarRepository;

    @Autowired
    private ReservaLibroRepository reservaRepository;

    @Autowired
    private DevolucionRepository devolucionRepository;

    @Transactional(readOnly = true)
    public byte[] generarReporteCatalogoLibros() {
        List<ReporteCatalogoLibroDto> filas = libroRepository.obtenerDatosReporteCatalogoLibros();
        return generarLibroExcel(HOJA_CATALOGO_LIBROS, ENCABEZADOS_CATALOGO_LIBROS, (hoja, estilos, anchos) -> {
            int numFila = 1;
            for (ReporteCatalogoLibroDto registro : filas) {
                Row fila = hoja.createRow(numFila++);
                escribirCeldaTexto(fila, 0, textoConVacio(registro.titulo(), TEXTO_NO_APLICA), estilos.texto(), anchos);
                escribirCeldaTexto(fila, 1, textoConVacio(registro.autor(), TEXTO_NO_APLICA), estilos.texto(), anchos);
                escribirCeldaTexto(fila, 2, textoConVacio(registro.isbn(), TEXTO_NO_APLICA), estilos.texto(), anchos);
                escribirCeldaTexto(fila, 3, textoConVacio(registro.genero(), TEXTO_NO_APLICA), estilos.texto(), anchos);
                escribirCeldaTexto(fila, 4, textoConVacio(registro.editorial(), TEXTO_NO_APLICA), estilos.texto(), anchos);
                escribirCeldaFecha(fila, 5, registro.fechaPublicacion(), estilos.fecha(), anchos);
                escribirCeldaEntero(fila, 6, valorConteo(registro.totalEjemplares()), estilos.entero(), anchos);
            }
        });
    }

    @Transactional(readOnly = true)
    public byte[] generarReporteEjemplares() {
        List<ReporteEjemplarDto> filas = ejemplarRepository.obtenerDatosReporteEjemplares();
        return generarLibroExcel(HOJA_EJEMPLARES, ENCABEZADOS_EJEMPLARES, (hoja, estilos, anchos) -> {
            int numFila = 1;
            for (ReporteEjemplarDto registro : filas) {
                Row fila = hoja.createRow(numFila++);
                escribirCeldaTexto(fila, 0, textoObligatorio(registro.codigoEjemplar()), estilos.texto(), anchos);
                escribirCeldaTexto(fila, 1, textoObligatorio(registro.tituloLibro()), estilos.texto(), anchos);
                escribirCeldaTexto(fila, 2, formatearEstadoEjemplar(registro.estado()), estilos.texto(), anchos);
                escribirCeldaTexto(fila, 3, textoObligatorio(registro.estante()), estilos.texto(), anchos);
                escribirCeldaTexto(fila, 4, textoObligatorio(registro.posicion()), estilos.texto(), anchos);
                escribirCeldaEntero(fila, 5, valorConteo(registro.vecesPrestado()), estilos.entero(), anchos);
                escribirCeldaEntero(fila, 6, valorConteo(registro.daniosRegistrados()), estilos.entero(), anchos);
            }
        });
    }

    @Transactional(readOnly = true)
    public byte[] generarReportePrestamos(LocalDate desde, LocalDate hasta) {
        return generarReportePrestamos(desde, hasta, LocalDate.now());
    }

    @Transactional(readOnly = true)
    public byte[] generarReportePrestamos(LocalDate desde, LocalDate hasta, LocalDate fechaGeneracion) {
        List<ReportePrestamoDto> filas = obtenerFilasPrestamos(desde, hasta);
        LocalDate fechaCorte = (fechaGeneracion != null) ? fechaGeneracion : LocalDate.now();

        return generarLibroExcel(HOJA_PRESTAMOS, ENCABEZADOS_PRESTAMOS, (hoja, estilos, anchos) -> {
            int numFila = 1;
            for (ReportePrestamoDto registro : filas) {
                Row fila = hoja.createRow(numFila++);

                String lector = formatearNombreCompleto(registro.nombresLector(), registro.apellidosLector());
                String titulo = textoObligatorio(registro.tituloLibro());
                String estado = formatearEstadoReserva(registro.estado());
                LocalDate fechaReserva = registro.fechaReserva() != null ? registro.fechaReserva().toLocalDate() : null;
                String fechaEntrega = formatearFechaEntregaPrestamo(registro.estado(), registro.fechaEntrega());
                String fechaDevolucion = formatearFechaDevolucionPrestamo(registro.estado(), registro.fechaDevolucion());
                long diasEnPoder = calcularDiasEnPoderDelLector(
                        registro.estado(),
                        registro.fechaEntrega(),
                        registro.fechaDevolucion(),
                        fechaCorte
                );

                escribirCeldaTexto(fila, 0, lector, estilos.texto(), anchos);
                escribirCeldaTexto(fila, 1, titulo, estilos.texto(), anchos);
                escribirCeldaTexto(fila, 2, estado, estilos.texto(), anchos);
                escribirCeldaFecha(fila, 3, fechaReserva, estilos.fecha(), anchos);
                escribirCeldaTexto(fila, 4, fechaEntrega, estilos.texto(), anchos);
                escribirCeldaTexto(fila, 5, fechaDevolucion, estilos.texto(), anchos);
                escribirCeldaEntero(fila, 6, diasEnPoder, estilos.entero(), anchos);
            }
        });
    }

    @Transactional(readOnly = true)
    public byte[] generarReporteDevoluciones(LocalDate desde, LocalDate hasta) {
        List<ReporteDevolucionDto> filas = obtenerFilasDevoluciones(desde, hasta);

        return generarLibroExcel(HOJA_DEVOLUCIONES, ENCABEZADOS_DEVOLUCIONES, (hoja, estilos, anchos) -> {
            int numFila = 1;
            for (ReporteDevolucionDto registro : filas) {
                Row fila = hoja.createRow(numFila++);

                boolean esConforme = Boolean.TRUE.equals(registro.conforme());
                LocalDate fechaEntrega = registro.fechaEntrega() != null ? registro.fechaEntrega().toLocalDate() : null;
                LocalDate fechaDevolucion = registro.fechaDevolucion() != null ? registro.fechaDevolucion().toLocalDate() : null;

                escribirCeldaTexto(fila, 0, formatearNombreCompleto(registro.nombresLector(), registro.apellidosLector()), estilos.texto(), anchos);
                escribirCeldaTexto(fila, 1, textoConVacio(registro.telefonoLector(), TEXTO_NO_REGISTRADO), estilos.texto(), anchos);
                escribirCeldaTexto(fila, 2, textoObligatorio(registro.correoLector()), estilos.texto(), anchos);
                escribirCeldaTexto(fila, 3, textoObligatorio(registro.tituloLibro()), estilos.texto(), anchos);
                escribirCeldaTexto(fila, 4, textoObligatorio(registro.codigoEjemplar()), estilos.texto(), anchos);
                escribirCeldaTexto(fila, 5, formatearEstadoEjemplar(registro.estadoActualEjemplar()), estilos.texto(), anchos);
                escribirCeldaFecha(fila, 6, fechaEntrega, estilos.fecha(), anchos);
                escribirCeldaFecha(fila, 7, fechaDevolucion, estilos.fecha(), anchos);
                escribirCeldaTexto(fila, 8, esConforme ? "Sí" : "No", estilos.texto(), anchos);
                escribirCeldaTexto(fila, 9, formatearGravedadDanio(esConforme, registro.danioGrave()), estilos.texto(), anchos);
                escribirCeldaTexto(fila, 10, formatearEstadoSancion(esConforme, registro.sancionCumplida()), estilos.texto(), anchos);
                escribirCeldaTexto(fila, 11, formatearFechaSancion(esConforme, registro.fechaSancion()), estilos.texto(), anchos);
            }
        });
    }

    private byte[] generarLibroExcel(String nombreHoja, String[] encabezados, EscritorFilas escritor) {
        try (SXSSFWorkbook workbook = new SXSSFWorkbook(VENTANA_STREAMING_FILAS);
             ByteArrayOutputStream salida = new ByteArrayOutputStream()) {

            SXSSFSheet hoja = workbook.createSheet(nombreHoja);
            hoja.createFreezePane(0, 1);

            EstilosLibro estilos = crearEstilos(workbook);
            int[] anchosMaximos = escribirEncabezados(hoja, encabezados, estilos.encabezado());

            escritor.escribir(hoja, estilos, anchosMaximos);

            aplicarAnchosColumnas(hoja, anchosMaximos);
            workbook.write(salida);
            workbook.dispose();
            return salida.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException("Error al generar el archivo Excel: " + nombreHoja, ex);
        }
    }

    private List<ReportePrestamoDto> obtenerFilasPrestamos(LocalDate desde, LocalDate hasta) {
        if (desde == null && hasta == null) {
            return reservaRepository.obtenerDatosReportePrestamos();
        }
        LocalDateTime inicio = (desde != null) ? desde.atStartOfDay() : LIMITE_MIN_FECHA;
        LocalDateTime finExclusiva = (hasta != null) ? hasta.plusDays(1).atStartOfDay() : LIMITE_MAX_FECHA_EXCLUSIVA;
        return reservaRepository.obtenerDatosReportePrestamosPorRango(inicio, finExclusiva);
    }

    private List<ReporteDevolucionDto> obtenerFilasDevoluciones(LocalDate desde, LocalDate hasta) {
        if (desde == null && hasta == null) {
            return devolucionRepository.obtenerDatosReporteDevoluciones();
        }
        LocalDateTime inicio = (desde != null) ? desde.atStartOfDay() : LIMITE_MIN_FECHA;
        LocalDateTime finExclusiva = (hasta != null) ? hasta.plusDays(1).atStartOfDay() : LIMITE_MAX_FECHA_EXCLUSIVA;
        return devolucionRepository.obtenerDatosReporteDevolucionesPorRango(inicio, finExclusiva);
    }

    private String formatearFechaEntregaPrestamo(EstadoReservaLibro estado, LocalDateTime fechaEntrega) {
        if (estado == EstadoReservaLibro.CANCELADO || fechaEntrega == null) {
            return TEXTO_NO_APLICA;
        }
        return fechaEntrega.toLocalDate().format(FORMATO_FECHA_TEXTO);
    }

    private String formatearFechaDevolucionPrestamo(EstadoReservaLibro estado, LocalDateTime fechaDevolucion) {
        if (estado == EstadoReservaLibro.CANCELADO) {
            return TEXTO_NO_APLICA;
        }
        if (fechaDevolucion != null) {
            return fechaDevolucion.toLocalDate().format(FORMATO_FECHA_TEXTO);
        }
        return TEXTO_NO_DEVUELTO;
    }

    private long calcularDiasEnPoderDelLector(
            EstadoReservaLibro estado,
            LocalDateTime fechaEntrega,
            LocalDateTime fechaDevolucion,
            LocalDate fechaGeneracion) {
        if (estado == EstadoReservaLibro.CANCELADO || fechaEntrega == null) {
            return 0L;
        }
        LocalDate inicio = fechaEntrega.toLocalDate();
        LocalDate fin = (fechaDevolucion != null) ? fechaDevolucion.toLocalDate() : fechaGeneracion;
        return ChronoUnit.DAYS.between(inicio, fin) + 1L;
    }

    private String formatearGravedadDanio(boolean esConforme, Boolean danioGrave) {
        if (esConforme || danioGrave == null) {
            return TEXTO_NO_APLICA;
        }
        return danioGrave ? "Grave" : "Leve";
    }

    private String formatearEstadoSancion(boolean esConforme, Boolean sancionCumplida) {
        if (esConforme || sancionCumplida == null) {
            return TEXTO_NO_APLICA;
        }
        return sancionCumplida ? "Cumplida" : "Pendiente";
    }

    private String formatearFechaSancion(boolean esConforme, LocalDateTime fechaSancion) {
        if (esConforme || fechaSancion == null) {
            return TEXTO_NO_APLICA;
        }
        return fechaSancion.toLocalDate().format(FORMATO_FECHA_TEXTO);
    }

    private long valorConteo(Long conteo) {
        return (conteo != null) ? conteo : 0L;
    }

    private String formatearNombreCompleto(String nombres, String apellidos) {
        String n = textoObligatorio(nombres);
        String a = textoObligatorio(apellidos);
        if (n.isEmpty()) {
            return a;
        }
        if (a.isEmpty()) {
            return n;
        }
        return n + " " + a;
    }

    private String textoObligatorio(String valor) {
        return (valor == null) ? "" : valor.trim();
    }

    private String textoConVacio(String valor, String textoSiVacio) {
        if (valor == null) {
            return textoSiVacio;
        }
        String limpio = valor.trim();
        return limpio.isEmpty() ? textoSiVacio : limpio;
    }

    private String formatearEstadoEjemplar(EstadoEjemplar estado) {
        if (estado == null) {
            return "";
        }
        return switch (estado) {
            case DISPONIBLE -> "Disponible";
            case RESERVADO -> "Reservado";
            case PRESTADO -> "Prestado";
            case EN_REPARACION -> "En reparación";
        };
    }

    private String formatearEstadoReserva(EstadoReservaLibro estado) {
        if (estado == null) {
            return "";
        }
        return switch (estado) {
            case ENTREGADO -> "Entregado";
            case DEVUELTO -> "Devuelto";
            case CON_RETRASO -> "Con retraso";
            case CANCELADO -> "Cancelado";
            case PENDIENTE -> "Pendiente";
        };
    }

    private EstilosLibro crearEstilos(SXSSFWorkbook workbook) {
        DataFormat dataFormat = workbook.createDataFormat();

        Font fuenteEncabezado = workbook.createFont();
        fuenteEncabezado.setBold(true);

        XSSFCellStyle estiloEncabezado = (XSSFCellStyle) workbook.createCellStyle();
        estiloEncabezado.setFont(fuenteEncabezado);
        estiloEncabezado.setFillForegroundColor(
                new XSSFColor(new byte[]{(byte) 0xD9, (byte) 0xD9, (byte) 0xD9}, new DefaultIndexedColorMap())
        );
        estiloEncabezado.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        CellStyle estiloTexto = workbook.createCellStyle();
        estiloTexto.setDataFormat(dataFormat.getFormat("@"));

        CellStyle estiloFecha = workbook.createCellStyle();
        estiloFecha.setDataFormat(dataFormat.getFormat("dd/mm/yyyy"));

        CellStyle estiloEntero = workbook.createCellStyle();
        estiloEntero.setDataFormat(dataFormat.getFormat("0"));

        return new EstilosLibro(estiloEncabezado, estiloTexto, estiloFecha, estiloEntero);
    }

    private int[] escribirEncabezados(Sheet hoja, String[] encabezados, CellStyle estiloEncabezado) {
        int[] anchosMaximos = new int[encabezados.length];
        Row filaEncabezado = hoja.createRow(0);
        for (int i = 0; i < encabezados.length; i++) {
            Cell celda = filaEncabezado.createCell(i);
            celda.setCellValue(encabezados[i]);
            celda.setCellStyle(estiloEncabezado);
            anchosMaximos[i] = Math.max(ANCHO_MINIMO_CARACTERES, encabezados[i].length());
        }
        return anchosMaximos;
    }

    private void escribirCeldaTexto(Row fila, int columna, String valor, CellStyle estilo, int[] anchosMaximos) {
        Cell celda = fila.createCell(columna);
        String contenido = (valor != null) ? valor : "";
        celda.setCellValue(contenido);
        celda.setCellStyle(estilo);
        if (contenido.length() > anchosMaximos[columna]) {
            anchosMaximos[columna] = contenido.length();
        }
    }

    private void escribirCeldaFecha(Row fila, int columna, LocalDate fecha, CellStyle estilo, int[] anchosMaximos) {
        Cell celda = fila.createCell(columna);
        celda.setCellStyle(estilo);
        if (fecha != null) {
            celda.setCellValue(fecha);
            if (10 > anchosMaximos[columna]) {
                anchosMaximos[columna] = 10;
            }
        }
    }

    private void escribirCeldaEntero(Row fila, int columna, long valor, CellStyle estilo, int[] anchosMaximos) {
        Cell celda = fila.createCell(columna);
        celda.setCellValue(valor);
        celda.setCellStyle(estilo);
        int longitud = Long.toString(valor).length();
        if (longitud > anchosMaximos[columna]) {
            anchosMaximos[columna] = longitud;
        }
    }

    private void aplicarAnchosColumnas(Sheet hoja, int[] anchosMaximos) {
        for (int i = 0; i < anchosMaximos.length; i++) {
            int caracteres = Math.min(anchosMaximos[i] + MARGEN_ANCHO_CARACTERES, MAX_CARACTERES_COLUMNA_EXCEL);
            hoja.setColumnWidth(i, caracteres * 256);
        }
    }

    @FunctionalInterface
    private interface EscritorFilas {
        void escribir(SXSSFSheet hoja, EstilosLibro estilos, int[] anchosMaximos);
    }

    private record EstilosLibro(
            CellStyle encabezado,
            CellStyle texto,
            CellStyle fecha,
            CellStyle entero
    ) {
    }
}
