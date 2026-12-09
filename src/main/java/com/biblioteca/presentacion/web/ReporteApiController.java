package com.biblioteca.presentacion.web;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.negocio.service.ReporteService;

@CrossOrigin(
        origins = {
                "http://localhost:4200",
                "http://127.0.0.1:4200",
                "https://andrle0600.github.io",
                "http://proyecto-ate-frontend-2026-010429757104-us-east-2-an.s3-website.us-east-2.amazonaws.com"
        },
        allowCredentials = "true",
        exposedHeaders = {HttpHeaders.CONTENT_DISPOSITION}
)
@RestController
@RequestMapping("/api/reportes")
@PreAuthorize("hasRole('ADMIN')")
public class ReporteApiController {

    private static final MediaType MEDIA_TYPE_XLSX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    );

    @Autowired
    private ReporteService reporteService;

    @GetMapping("/catalogo-libros")
    public ResponseEntity<byte[]> descargarReporteCatalogoLibros() {
        byte[] contenido = reporteService.generarReporteCatalogoLibros();
        return construirRespuestaExcel(contenido, "Catálogo de libros.xlsx");
    }

    @GetMapping("/ejemplares")
    public ResponseEntity<byte[]> descargarReporteEjemplares() {
        byte[] contenido = reporteService.generarReporteEjemplares();
        return construirRespuestaExcel(contenido, "Ejemplares.xlsx");
    }

    @GetMapping("/prestamos")
    public ResponseEntity<byte[]> descargarReportePrestamos(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        byte[] contenido = reporteService.generarReportePrestamos(desde, hasta);
        return construirRespuestaExcel(contenido, "Préstamos.xlsx");
    }

    @GetMapping("/devoluciones")
    public ResponseEntity<byte[]> descargarReporteDevoluciones(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        byte[] contenido = reporteService.generarReporteDevoluciones(desde, hasta);
        return construirRespuestaExcel(contenido, "Devoluciones.xlsx");
    }

    private ResponseEntity<byte[]> construirRespuestaExcel(byte[] contenido, String nombreArchivo) {
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(nombreArchivo, StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(MEDIA_TYPE_XLSX)
                .contentLength(contenido.length)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, HttpHeaders.CONTENT_DISPOSITION)
                .body(contenido);
    }
}
