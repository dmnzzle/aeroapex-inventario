package com.aeroapex.inventario.controller;

import com.aeroapex.inventario.dto.ActualizarExistenciasRequest;
import com.aeroapex.inventario.dto.ActualizarPreciosRequest;
import com.aeroapex.inventario.dto.ActualizarProductoRequest;
import com.aeroapex.inventario.dto.CrearProductoRequest;
import com.aeroapex.inventario.dto.MovimientoResponse;
import com.aeroapex.inventario.dto.PaginaResponse;
import com.aeroapex.inventario.dto.ProductoResponse;
import com.aeroapex.inventario.entity.Categoria;
import com.aeroapex.inventario.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/productos")
@Tag(name = "1. Productos e inventario")
public class ProductoController {

    private final ProductoService servicio;

    public ProductoController(ProductoService servicio) {
        this.servicio = servicio;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar un producto")
    public ProductoResponse crear(@Valid @RequestBody CrearProductoRequest datos) {
        return servicio.crear(datos);
    }

    @GetMapping
    @Operation(summary = "Consultar el inventario", description = "El texto se busca en nombre, SKU y marca.")
    public PaginaResponse<ProductoResponse> consultar(
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) Categoria categoria,
            @RequestParam(defaultValue = "false") boolean soloStockBajo,
            @RequestParam(defaultValue = "false") boolean incluirInactivos,
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamano) {
        return servicio.consultar(texto, categoria, soloStockBajo, incluirInactivos, pagina, tamano);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar un producto")
    public ProductoResponse obtener(@PathVariable Long id) {
        return servicio.obtener(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar los datos de un producto")
    public ProductoResponse actualizarDatos(@PathVariable Long id,
                                            @Valid @RequestBody ActualizarProductoRequest datos) {
        return servicio.actualizarDatos(id, datos);
    }

    @PatchMapping("/{id}/precios")
    @Operation(summary = "Actualizar los precios", description = "No modifica las ventas ya registradas.")
    public ProductoResponse actualizarPrecios(@PathVariable Long id,
                                              @Valid @RequestBody ActualizarPreciosRequest datos) {
        return servicio.actualizarPrecios(id, datos);
    }

    @PatchMapping("/{id}/existencias")
    @Operation(summary = "Actualizar las existencias",
            description = "ENTRADA suma, SALIDA resta y AJUSTE fija la cantidad contada.")
    public ProductoResponse actualizarExistencias(@PathVariable Long id,
                                                  @Valid @RequestBody ActualizarExistenciasRequest datos) {
        return servicio.actualizarExistencias(id, datos);
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Activar o desactivar un producto",
            description = "Un producto inactivo no se puede vender, pero conserva su historial.")
    public ProductoResponse cambiarEstado(@PathVariable Long id, @RequestParam boolean activo) {
        return servicio.cambiarEstado(id, activo);
    }

    @GetMapping("/{id}/movimientos")
    @Operation(summary = "Consultar los movimientos de existencias de un producto")
    public PaginaResponse<MovimientoResponse> movimientos(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamano) {
        return servicio.consultarMovimientos(id, pagina, tamano);
    }
}
