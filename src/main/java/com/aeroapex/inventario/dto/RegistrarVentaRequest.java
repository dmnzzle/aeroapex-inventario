package com.aeroapex.inventario.dto;

import com.aeroapex.inventario.entity.MetodoPago;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record RegistrarVentaRequest(
        @Schema(example = "Cliente de mostrador", description = "Opcional")
        @Size(max = 120)
        String cliente,

        @Schema(example = "EFECTIVO")
        @NotNull(message = "El método de pago es obligatorio")
        MetodoPago metodoPago,

        @NotEmpty(message = "La venta debe tener al menos un producto")
        List<@NotNull(message = "El producto no puede estar vacío") @Valid Item> items
) {

    public record Item(
            @Schema(example = "1")
            @NotNull(message = "El producto es obligatorio")
            Long productoId,

            @Schema(example = "2")
            @NotNull(message = "La cantidad es obligatoria")
            @Positive(message = "La cantidad debe ser mayor que cero")
            Integer cantidad
    ) {
    }
}
