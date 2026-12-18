-- Productos de demostración: nombres, marcas y precios son ficticios.
INSERT INTO productos (sku, nombre, marca, categoria, precio_costo, precio_venta,
                       existencias, stock_minimo, creado_en, actualizado_en)
VALUES
    ('CAS-001', 'Casco integral negro mate talla L',  'Marca demo', 'CASCOS',        180000, 269000, 12, 4, LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('GUA-001', 'Guantes con protección talla M',     'Marca demo', 'PROTECCION',     38000,  65000, 20, 6, LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('ILU-001', 'Exploradora LED (par)',              'Marca demo', 'ILUMINACION',    55000,  95000,  8, 5, LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('ESP-001', 'Espejos retrovisores universales',   'Marca demo', 'ESPEJOS',        28000,  49000, 15, 5, LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('EQU-001', 'Maletero trasero de 45 litros',      'Marca demo', 'EQUIPAJE',      145000, 219000,  3, 3, LOCALTIMESTAMP, LOCALTIMESTAMP),
    ('ELE-001', 'Soporte de celular con carga USB',   'Marca demo', 'ELECTRONICA',    32000,  59000, 25, 8, LOCALTIMESTAMP, LOCALTIMESTAMP);

INSERT INTO movimientos_inventario (producto_id, tipo, existencia_anterior, existencia_nueva, motivo, fecha)
SELECT id, 'ENTRADA', 0, existencias, 'Inventario inicial', creado_en FROM productos;
