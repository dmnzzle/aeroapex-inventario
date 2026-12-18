package com.aeroapex.inventario.service;

import com.aeroapex.inventario.exception.SolicitudInvalidaException;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Rango de fechas con ambos días incluidos. */
record Periodo(LocalDate desde, LocalDate hasta) {

    Periodo {
        if (desde.isAfter(hasta)) {
            throw new SolicitudInvalidaException("La fecha 'desde' no puede ser posterior a la fecha 'hasta'");
        }
    }

    LocalDateTime inicio() {
        return desde.atStartOfDay();
    }

    /** Primer instante fuera del periodo: las ventas del último día quedan incluidas completas. */
    LocalDateTime fin() {
        return hasta.plusDays(1).atStartOfDay();
    }
}
