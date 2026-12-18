package com.aeroapex.inventario.dto;

import com.aeroapex.inventario.entity.Categoria;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CrearProductoRequest(
        @Schema(example = "CHA-001", description = "Código único del producto")
        @NotBlank(message = "El SKU es obligatorio") @Size(max = 30)
        String sku,

        @Schema(example = "Chaqueta reflectiva talla L")
        @NotBlank(message = "El nombre es obligatorio") @Size(max = 120)
        String nombre,

        @Schema(example = "Chaqueta impermeable con franjas reflectivas")
        @Size(max = 500)
        String descripcion,

        @Schema(example = "Marca demo")
        @Size(max = 60)
        String marca,

        @Schema(example = "PROTECCION")
        @NotNull(message = "La categoría es obligatoria")
        Categoria categoria,

        @Schema(example = "95000")
        @NotNull(message = "El precio de costo es obligatorio")
        @PositiveOrZero(message = "El precio de costo no puede ser negativo") @Digits(integer = 10, fraction = 2)
        BigDecimal precioCosto,

        @Schema(example = "159000")
        @NotNull(message = "El precio de venta es obligatorio")
        @DecimalMin(value = "0.01", message = "El precio de venta debe ser mayor que cero")
        @Digits(integer = 10, fraction = 2)
        BigDecimal precioVenta,

        @Schema(example = "10")
        @NotNull(message = "Las existencias son obligatorias")
        @PositiveOrZero(message = "Las existencias no pueden ser negativas")
        Integer existencias,

        @Schema(example = "3", description = "Cantidad a partir de la cual se genera la alerta de stock bajo")
        @NotNull(message = "El stock mínimo es obligatorio")
        @PositiveOrZero(message = "El stock mínimo no puede ser negativo")
        Integer stockMinimo
) {
}
