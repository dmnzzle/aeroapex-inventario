package com.aeroapex.inventario.entity;

public enum TipoMovimiento {
    /** Suma unidades: compras a proveedores o devoluciones. */
    ENTRADA,
    /** Resta unidades: daños, pérdidas o uso interno. */
    SALIDA,
    /** Reemplaza las existencias por la cantidad contada físicamente. */
    AJUSTE,
    /** Lo genera el sistema al registrar una venta. */
    VENTA
}
