package com.aeroapex.inventario.service;

import com.aeroapex.inventario.entity.Categoria;
import com.aeroapex.inventario.entity.Producto;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

final class DatosPrueba {

    /** 15 de marzo de 2026, 10:00 a. m. en Bogotá. */
    static final Clock RELOJ =
            Clock.fixed(Instant.parse("2026-03-15T15:00:00Z"), ZoneId.of("America/Bogota"));

    private DatosPrueba() {
    }

    static Producto producto(Long id, String nombre, long costo, long precio, int existencias) {
        LocalDateTime ahora = LocalDateTime.now(RELOJ);
        Producto producto = new Producto("SKU-" + id, existencias, ahora);
        producto.actualizarDatos(nombre, null, "Marca demo", Categoria.OTROS, 3, ahora);
        producto.actualizarPrecios(BigDecimal.valueOf(costo), BigDecimal.valueOf(precio), ahora);
        asignarId(producto, id);
        return producto;
    }

    /** El id lo genera la base de datos; en las pruebas unitarias se asigna por reflexión. */
    private static void asignarId(Producto producto, Long id) {
        try {
            Field campo = Producto.class.getDeclaredField("id");
            campo.setAccessible(true);
            campo.set(producto, id);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
