package com.aeroapex.inventario.controller;

import com.aeroapex.inventario.dto.PaginaResponse;
import com.aeroapex.inventario.dto.RegistrarVentaRequest;
import com.aeroapex.inventario.dto.VentaResponse;
import com.aeroapex.inventario.dto.VentaResumenResponse;
import com.aeroapex.inventario.service.VentaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ventas")
@Tag(name = "2. Ventas")
public class VentaController {

    private final VentaService servicio;

    public VentaController(VentaService servicio) {
        this.servicio = servicio;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar una venta",
            description = "Descuenta las existencias automáticamente. Si falta stock de algún producto, "
                    + "la venta completa se rechaza.")
    public VentaResponse registrar(@Valid @RequestBody RegistrarVentaRequest solicitud) {
        return servicio.registrar(solicitud);
    }

    @GetMapping
    @Operation(summary = "Consultar el historial de ventas", description = "De la más reciente a la más antigua.")
    public PaginaResponse<VentaResumenResponse> consultar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) String cliente,
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamano) {
        return servicio.consultar(desde, hasta, cliente, pagina, tamano);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar el detalle de una venta")
    public VentaResponse obtener(@PathVariable Long id) {
        return servicio.obtener(id);
    }
}
