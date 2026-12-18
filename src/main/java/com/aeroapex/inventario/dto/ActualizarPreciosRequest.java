package com.aeroapex.inventario.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public record ActualizarPreciosRequest(
        @Schema(example = "185000")
        @NotNull(message = "El precio de costo es obligatorio")
        @PositiveOrZero(message = "El precio de costo no puede ser negativo") @Digits(integer = 10, fraction = 2)
        BigDecimal precioCosto,

        @Schema(example = "279000")
        @NotNull(message = "El precio de venta es obligatorio")
        @DecimalMin(value = "0.01", message = "El precio de venta debe ser mayor que cero")
        @Digits(integer = 10, fraction = 2)
        BigDecimal precioVenta
) {
}
