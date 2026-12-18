package com.aeroapex.inventario.dto;

import com.aeroapex.inventario.entity.Categoria;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ActualizarProductoRequest(
        @Schema(example = "Casco integral negro mate talla L")
        @NotBlank(message = "El nombre es obligatorio") @Size(max = 120)
        String nombre,

        @Schema(example = "Casco con visor antiempañante")
        @Size(max = 500)
        String descripcion,

        @Schema(example = "Marca demo")
        @Size(max = 60)
        String marca,

        @Schema(example = "CASCOS")
        @NotNull(message = "La categoría es obligatoria")
        Categoria categoria,

        @Schema(example = "4")
        @NotNull(message = "El stock mínimo es obligatorio")
        @PositiveOrZero(message = "El stock mínimo no puede ser negativo")
        Integer stockMinimo
) {
}
