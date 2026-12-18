package com.aeroapex.inventario.integracion;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Recorre la API completa contra PostgreSQL, con los productos de ejemplo de la migración V2.
 * Requiere una base de datos disponible: se activa con PRUEBAS_INTEGRACION=true.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@EnabledIfEnvironmentVariable(named = "PRUEBAS_INTEGRACION", matches = "true")
class ApiIntegracionTest {

    @Autowired
    private MockMvc api;

    @Test
    void registraUnProductoYLoEncuentraEnElInventario() throws Exception {
        api.perform(post("/api/productos").contentType(MediaType.APPLICATION_JSON).content("""
                        {"sku": "prueba-1", "nombre": "Producto de prueba", "categoria": "LUJOS",
                         "precioCosto": 1000, "precioVenta": 2000, "existencias": 5, "stockMinimo": 1}
                        """))
                .andExpect(status().isCreated());

        api.perform(get("/api/productos").param("texto", "prueba-1").param("categoria", "LUJOS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido", hasSize(1)))
                .andExpect(jsonPath("$.contenido[0].sku").value("PRUEBA-1"));
    }

    @Test
    void laVentaDescuentaExistenciasYApareceEnHistorialYReportes() throws Exception {
        api.perform(post("/api/ventas").contentType(MediaType.APPLICATION_JSON).content("""
                        {"cliente": "Cliente integración", "metodoPago": "NEQUI",
                         "items": [{"productoId": 1, "cantidad": 2}, {"productoId": 2, "cantidad": 1}]}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(603000.0));

        api.perform(get("/api/productos/1")).andExpect(jsonPath("$.existencias").value(10));
        api.perform(get("/api/productos/1/movimientos")).andExpect(jsonPath("$.contenido[0].cambio").value(-2));
        api.perform(get("/api/ventas").param("cliente", "integración"))
                .andExpect(jsonPath("$.totalElementos").value(1));
        api.perform(get("/api/reportes/ventas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ingresos").value(603000.0))
                .andExpect(jsonPath("$.utilidadBruta").value(205000.0));
        api.perform(get("/api/reportes/productos-mas-vendidos"))
                .andExpect(jsonPath("$[0].sku").value("CAS-001"))
                .andExpect(jsonPath("$[0].unidades").value(2));
        api.perform(get("/api/reportes/ventas.csv")).andExpect(status().isOk());
    }

    @Test
    void elReporteDeInventarioIncluyeLosProductosConStockBajo() throws Exception {
        api.perform(get("/api/reportes/inventario"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockBajo[0].sku").value("EQU-001"));
        api.perform(get("/api/productos").param("soloStockBajo", "true"))
                .andExpect(jsonPath("$.contenido", hasSize(1)));
    }

    @Test
    void respondeConElCodigoHttpCorrectoEnCadaError() throws Exception {
        api.perform(get("/api/productos/999999")).andExpect(status().isNotFound());
        api.perform(get("/api/productos").param("tamano", "0")).andExpect(status().isBadRequest());
        api.perform(post("/api/ventas").contentType(MediaType.APPLICATION_JSON).content("""
                        {"metodoPago": "EFECTIVO", "items": [{"productoId": 1, "cantidad": 9999}]}
                        """))
                .andExpect(status().isConflict());
        api.perform(patch("/api/productos/1/precios").contentType(MediaType.APPLICATION_JSON).content("""
                        {"precioCosto": 100, "precioVenta": -5}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.precioVenta").exists());
    }

    @Test
    void laRaizMuestraLaPantallaWeb() throws Exception {
        api.perform(get("/")).andExpect(status().isOk()).andExpect(forwardedUrl("index.html"));
        api.perform(get("/js/app.js")).andExpect(status().isOk());
    }

    @Test
    void publicaLaDocumentacionOpenApi() throws Exception {
        api.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/ventas']").exists());
    }
}
