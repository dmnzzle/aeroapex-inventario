package com.aeroapex.inventario.dto;

import com.aeroapex.inventario.entity.MovimientoInventario;
import com.aeroapex.inventario.entity.TipoMovimiento;
import java.time.LocalDateTime;

public record MovimientoResponse(
        Long id,
        LocalDateTime fecha,
        TipoMovimiento tipo,
        int existenciaAnterior,
        int cambio,
        int existenciaNueva,
        String motivo
) {

    public static MovimientoResponse desde(MovimientoInventario m) {
        return new MovimientoResponse(m.getId(), m.getFecha(), m.getTipo(), m.getExistenciaAnterior(),
                m.getExistenciaNueva() - m.getExistenciaAnterior(), m.getExistenciaNueva(), m.getMotivo());
    }
}
