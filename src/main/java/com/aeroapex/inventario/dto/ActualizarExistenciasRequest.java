package com.aeroapex.inventario.dto;

import com.aeroapex.inventario.entity.TipoMovimiento;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ActualizarExistenciasRequest(
        @Schema(example = "ENTRADA", allowableValues = {"ENTRADA", "SALIDA", "AJUSTE"})
        @NotNull(message = "El tipo de movimiento es obligatorio")
        TipoMovimiento tipo,

        @Schema(example = "10", description = "Unidades que entran o salen. En un AJUSTE, la cantidad real contada.")
        @NotNull(message = "La cantidad es obligatoria")
        @PositiveOrZero(message = "La cantidad no puede ser negativa")
        Integer cantidad,

        @Schema(example = "Compra a proveedor")
        @NotBlank(message = "El motivo es obligatorio") @Size(max = 200)
        String motivo
) {
}
