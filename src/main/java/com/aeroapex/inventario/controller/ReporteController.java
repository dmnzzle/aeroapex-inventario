package com.aeroapex.inventario.controller;

import com.aeroapex.inventario.dto.ProductoVendidoResponse;
import com.aeroapex.inventario.dto.ReporteInventarioResponse;
import com.aeroapex.inventario.dto.ReporteVentasResponse;
import com.aeroapex.inventario.service.ReporteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reportes")
@Tag(name = "3. Reportes", description = "Sin fechas, se toma desde el primer día del mes hasta hoy.")
public class ReporteController {

    /** Marca de orden de bytes: permite que Excel reconozca las tildes. */
    private static final String BOM = "\uFEFF";

    private final ReporteService servicio;

    public ReporteController(ReporteService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/ventas")
    @Operation(summary = "Resumen de ventas, costo y utilidad bruta del periodo")
    public ReporteVentasResponse ventas(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return servicio.ventas(desde, hasta);
    }

    @GetMapping("/productos-mas-vendidos")
    @Operation(summary = "Productos más vendidos del periodo")
    public List<ProductoVendidoResponse> masVendidos(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limite) {
        return servicio.masVendidos(desde, hasta, limite);
    }

    @GetMapping("/inventario")
    @Operation(summary = "Valor del inventario y productos con stock bajo")
    public ReporteInventarioResponse inventario() {
        return servicio.inventario();
    }

    @GetMapping(value = "/ventas.csv", produces = "text/csv")
    @Operation(summary = "Descargar las ventas del periodo para Excel")
    public ResponseEntity<byte[]> ventasCsv(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        byte[] archivo = (BOM + servicio.ventasCsv(desde, hasta)).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "text/csv; charset=UTF-8")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"ventas.csv\"")
                .body(archivo);
    }
}
